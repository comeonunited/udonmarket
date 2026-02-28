package com.udonmarket.backend.user.dto.response;

import lombok.*;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationResponse {
    private boolean isVerified;
    private String message;
    private Integer expiryMinutes;
}