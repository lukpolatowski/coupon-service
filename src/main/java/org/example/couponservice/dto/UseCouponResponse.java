package org.example.couponservice.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
@Builder
public class UseCouponResponse {
    private final boolean success;
    private final String code;
    private final String countryCode;
}
