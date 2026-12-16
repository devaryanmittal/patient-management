package com.pm.api_gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

@Component
public class JwtValidator {

    public static Claims validateAndExtractClaims(String token, SecretKey key) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

        } catch (ExpiredJwtException e) {
            System.out.println("JWT Validation Failed: Token is EXPIRED!");
            return null;

        } catch (SignatureException e) {
            System.out.println("JWT Validation Failed: INVALID SIGNATURE!");
            return null;

        } catch (JwtException e) {
            System.out.println("JWT Validation Failed: MALFORMED TOKEN!");
            return null;
        }
    }
}