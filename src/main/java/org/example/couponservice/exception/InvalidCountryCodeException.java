package org.example.couponservice.exception;

public class InvalidCountryCodeException extends RuntimeException {
    public InvalidCountryCodeException(String countryCode) {
        super("Country code " + countryCode + " is invalid");
    }
}
