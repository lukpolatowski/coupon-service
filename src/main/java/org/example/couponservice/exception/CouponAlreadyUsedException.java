package org.example.couponservice.exception;

public class CouponAlreadyUsedException extends RuntimeException {
    public CouponAlreadyUsedException(String code, Long userId) {
        super("Coupon " + code + " was already used by user id " + userId);
    }
}
