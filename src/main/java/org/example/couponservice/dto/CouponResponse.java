package org.example.couponservice.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
@Getter
public class CouponResponse {
    private final Long id;
    private final String code;
    private final Instant createdAt;
    private final int maxUses;
    private final int currentUses;
    private final String countryCode;
}
