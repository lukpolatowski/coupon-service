package org.example.couponservice.service

import org.example.couponservice.dto.Geolocation
import org.example.couponservice.exception.GeolocationRequestException
import org.example.couponservice.exception.GeolocationResponseException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import spock.lang.Specification

class GeolocationServiceSpec extends Specification {

    RestClient restClient = Mock()
    RestClient.RequestHeadersUriSpec uriSpec = Mock()
    RestClient.RequestHeadersSpec headersSpec = Mock()
    RestClient.ResponseSpec responseSpec = Mock()

    GeolocationService geolocationService = new GeolocationService(restClient)

    def IP = "111.11.11.11"

    def setup() {
        restClient.get() >> uriSpec
        uriSpec.uri("http://ip-api.com/json/{ip}?fields=countryCode", IP) >> headersSpec
        headersSpec.retrieve() >> responseSpec
    }

    def "should return country code when API responds correctly"() {
        given:
        def geolocation = new Geolocation("PL")
        responseSpec.body(Geolocation.class) >> geolocation

        when:
        def result = geolocationService.resolveCountryCode(IP)

        then:
        result == "PL"
    }

    def "should throw GeolocationResponseException when response is null"() {
        given:
        responseSpec.body(Geolocation.class) >> null

        when:
        geolocationService.resolveCountryCode(IP)

        then:
        def ex = thrown(GeolocationResponseException)
        ex.message.contains(IP)
    }

    def "should throw GeolocationResponseException when countryCode in response is null"() {
        given:
        def geolocation = new Geolocation(null)
        responseSpec.body(Geolocation.class) >> geolocation

        when:
        geolocationService.resolveCountryCode(IP)

        then:
        def ex = thrown(GeolocationResponseException)
        ex.message.contains(IP)
    }

    def "should throw GeolocationRequestException when RestClientException is thrown"() {
        given:
        responseSpec.body(Geolocation.class) >> { throw new RestClientException("connection refused") }

        when:
        geolocationService.resolveCountryCode(IP)

        then:
        def ex = thrown(GeolocationRequestException)
        ex.message.contains(IP)
    }
}
