package org.example.couponservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.couponservice.dto.Geolocation;
import org.example.couponservice.exception.GeolocationRequestException;
import org.example.couponservice.exception.GeolocationResponseException;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@Slf4j
@RequiredArgsConstructor
public class GeolocationService {
    private static final String GEOLOCATION_API_URL = "http://ip-api.com/json/{ip}?fields=countryCode";

    private final RestClient restClient;

    @Retryable(retryFor = GeolocationRequestException.class)
    public String resolveCountryCode(String ip) {
        ip = ip.replaceAll("^\\[|]$", "");
        try {
            Geolocation response = restClient.get()
                    .uri(GEOLOCATION_API_URL, ip)
                    .retrieve()
                    .body(Geolocation.class);
            if (response == null || response.getCountryCode() == null) {
                throw new GeolocationResponseException(ip);
            }
            return response.getCountryCode();
        } catch (RestClientException ex) {
            throw new GeolocationRequestException(ip, ex);
        }
    }
}
