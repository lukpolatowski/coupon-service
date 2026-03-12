package org.example.couponservice.exception;

public class InvalidCouponCountryException extends RuntimeException {
    public InvalidCouponCountryException(String code, String countryCode) {
        super("Coupon with code " + code + " is not available for country code " + countryCode);
    }
}
