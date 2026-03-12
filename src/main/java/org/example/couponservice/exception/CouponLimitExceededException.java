package org.example.couponservice.exception;

public class CouponLimitExceededException extends RuntimeException {
    public CouponLimitExceededException(String code) {
        super("Coupon limit for code " + code + " is exceeded");
    }
}
