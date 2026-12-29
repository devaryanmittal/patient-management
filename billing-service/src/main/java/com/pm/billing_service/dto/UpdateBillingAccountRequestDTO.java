package com.pm.billing_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateBillingAccountRequestDTO {

    @NotBlank(message = "Account type is required")
    @Size(max = 255, message = "Account type cannot exceed 255 characters")
    private String accountType;
}