package org.example.couponservice.service


import org.example.couponservice.dto.Geolocation
import org.example.couponservice.exception.GeolocationRequestException
import org.example.couponservice.exception.GeolocationResponseException
import org.spockframework.spring.SpringBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import spock.lang.Specification

@SpringBootTest
@ActiveProfiles("test")
class GeolocationServiceIntegrationSpec extends Specification {

    @Autowired
    GeolocationService geolocationService

    @SpringBean
    RestClient restClient = Mock()

    RestClient.RequestHeadersUriSpec uriSpec = Mock()
    RestClient.RequestHeadersSpec headersSpec = Mock()
    RestClient.ResponseSpec responseSpec = Mock()

    def setup() {
        restClient.get() >> uriSpec
        uriSpec.uri(*_) >> headersSpec
        headersSpec.retrieve() >> responseSpec
    }

    def "should retry 3 times and eventually succeed"() {
        given:
        def callCount = 0
        responseSpec.body(Geolocation.class) >> {
            callCount++
            if (callCount < 3) throw new RestClientException("fail $callCount")
            return new Geolocation("PL")
        }

        when:
        def result = geolocationService.resolveCountryCode("111.11.11.11")

        then:
        result == "PL"
        callCount == 3
    }

    def "should throw GeolocationRequestException after all retries exhausted"() {
        given:
        responseSpec.body(Geolocation.class) >> { throw new RestClientException("fail") }

        when:
        geolocationService.resolveCountryCode("111.11.11.11")

        then:
        thrown(GeolocationRequestException)
    }

    def "should not retry on GeolocationResponseException"() {
        given:
        responseSpec.body(Geolocation.class) >> null

        when:
        geolocationService.resolveCountryCode("111.11.11.11")

        then:
        thrown(GeolocationResponseException)
        1 * responseSpec.body(Geolocation.class)
    }
}
