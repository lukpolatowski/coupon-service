package org.example.couponservice.exception;

public class GeolocationRequestException extends RuntimeException {
    public GeolocationRequestException(String ip, Throwable cause) {
        super("Geolocation API call failed for ip: " + ip, cause);
    }
}
