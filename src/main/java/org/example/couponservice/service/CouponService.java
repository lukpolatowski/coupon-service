package org.example.couponservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.couponservice.dto.CouponResponse;
import org.example.couponservice.dto.CreateCouponRequest;
import org.example.couponservice.dto.UseCouponRequest;
import org.example.couponservice.dto.UseCouponResponse;
import org.example.couponservice.exception.*;
import org.example.couponservice.mapper.CouponMapper;
import org.example.couponservice.model.Coupon;
import org.example.couponservice.model.CouponUsage;
import org.example.couponservice.repository.CouponRepository;
import org.example.couponservice.repository.CouponUsageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class CouponService {

    private final CouponMapper couponMapper;
    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;
    private final GeolocationService geolocationService;

    @Transactional
    public CouponResponse createCoupon(CreateCouponRequest request) {
        String code = normalizeCode(request.getCode());

        validateCountryCode(request.getCountryCode());

        if (couponRepository.existsByCode(code)) {
            throw new CouponAlreadyExistsException(code);
        }
        Coupon coupon = couponMapper.toEntity(request);
        couponRepository.save(coupon);

        log.info("Created coupon {} for country code {} with {} uses", code, request.getCountryCode().toUpperCase(), request.getMaxUses());
        return couponMapper.toResponse(coupon);
    }

    @Transactional
    public UseCouponResponse useCoupon(UseCouponRequest request, String ip) {
        String code = normalizeCode(request.getCode());
        Coupon coupon = findCouponOrThrow(code);
        validateCountry(ip, coupon);
        Long userId = request.getUserId();
        validateUserUsage(userId, coupon);
        useCouponOrThrow(code);
        saveCouponUsage(coupon, userId);

        log.info("User id {} used coupon {}", userId, code);
        return UseCouponResponse.builder()
                .success(true)
                .code(code)
                .countryCode(coupon.getCountryCode())
                .build();
    }

    private void validateCountryCode(String countryCode) {
        countryCode = normalizeCode(countryCode);
        if (!Arrays.asList(Locale.getISOCountries()).contains(countryCode)) {
            throw new InvalidCountryCodeException(countryCode);
        }
    }

    private Coupon findCouponOrThrow(String code) {
        return couponRepository.findByCode(code)
                .orElseThrow(() -> new CouponNotFoundException(code));
    }

    private void validateCountry(String ip, Coupon coupon) {
        String resolvedCountryCode = geolocationService.resolveCountryCode(ip);
        if (!coupon.getCountryCode().equals(resolvedCountryCode)) {
            throw new InvalidCouponCountryException(coupon.getCode(), resolvedCountryCode);
        }
    }

    private void validateUserUsage(Long userId, Coupon coupon) {
        if (couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, userId)) {
            throw new CouponAlreadyUsedException(coupon.getCode(), userId);
        }
    }

    private void useCouponOrThrow(String code) {
        int updated = couponRepository.useCouponIfAvailable(code);
        if (updated == 0) {
            throw new CouponLimitExceededException(code);
        }
    }

    private void saveCouponUsage(Coupon coupon, Long userId) {
        CouponUsage couponUsage = CouponUsage.builder()
                .coupon(coupon)
                .userId(userId)
                .build();
        couponUsageRepository.save(couponUsage);
    }

    private String normalizeCode(String code) {
        return code.toUpperCase().trim();
    }
}
