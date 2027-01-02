package com.pm.doctor_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.doctor_service.dto.DoctorResponseDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DoctorCacheService {

    private static final String CACHE_PREFIX = "doctor:v1:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${doctor.cache.ttl-minutes:10}")
    private long cacheTtlMinutes;

    public Optional<DoctorResponseDTO> getDoctor(UUID doctorId) {

        String key = CACHE_PREFIX + doctorId;

        try {

            String cachedValue =
                    redisTemplate.opsForValue().get(key);

            if (cachedValue == null) {
                log.debug("Doctor cache MISS: {}", doctorId);
                return Optional.empty();
            }

            DoctorResponseDTO doctor =
                    objectMapper.readValue(
                            cachedValue,
                            DoctorResponseDTO.class
                    );

            log.debug("Doctor cache HIT: {}", doctorId);

            return Optional.ofNullable(doctor);

        } catch (DataAccessException | JsonProcessingException ex) {

            log.warn(
                    "Doctor cache read failed. Falling back to PostgreSQL"
            );

            return Optional.empty();
        }
    }

    public void cacheDoctor(DoctorResponseDTO doctor) {

        String key = CACHE_PREFIX + doctor.id();

        try {

            String value = objectMapper.writeValueAsString(doctor);

            redisTemplate.opsForValue().set(
                    key,
                    value,
                    Duration.ofMinutes(cacheTtlMinutes)
            );

            log.debug("Doctor cached: {}", doctor.id());

        } catch (DataAccessException | JsonProcessingException ex) {

            log.warn("Failed to cache doctor");
        }
    }

    public void evictDoctor(UUID doctorId) {

        try {

            redisTemplate.delete(CACHE_PREFIX + doctorId);

            log.debug("Doctor cache evicted: {}", doctorId);

        } catch (DataAccessException ex) {

            log.warn("Failed to evict doctor cache: {}", doctorId);
        }
    }

    public void evictAfterCommit(UUID doctorId) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        evictDoctor(doctorId);
                    }
                }
        );
    }
}