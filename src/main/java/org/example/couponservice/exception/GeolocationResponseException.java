package org.example.couponservice.exception;

public class GeolocationResponseException extends RuntimeException {
    public GeolocationResponseException(String ip) {
        super("Invalid geolocation response for ip: " + ip);
    }
}
