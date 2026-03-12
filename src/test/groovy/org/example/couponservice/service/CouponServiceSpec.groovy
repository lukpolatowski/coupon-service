package org.example.couponservice.service

import org.example.couponservice.dto.CouponResponse
import org.example.couponservice.dto.CreateCouponRequest
import org.example.couponservice.dto.UseCouponRequest
import org.example.couponservice.exception.*
import org.example.couponservice.mapper.CouponMapper
import org.example.couponservice.model.Coupon
import org.example.couponservice.model.CouponUsage
import org.example.couponservice.repository.CouponRepository
import org.example.couponservice.repository.CouponUsageRepository
import spock.lang.Specification

import java.time.Instant

class CouponServiceSpec extends Specification {
    def couponRepository = Mock(CouponRepository)
    def couponMapper = Mock(CouponMapper)
    def couponUsageRepository = Mock(CouponUsageRepository)
    def geolocationService = Mock(GeolocationService)

    def service = new CouponService(
            couponMapper,
            couponRepository,
            couponUsageRepository,
            geolocationService
    )

    def CODE = "TEST10"
    def IP = "111.11.11.11"
    def COUNTRY_CODE = "PL"
    def coupon = new Coupon(code: CODE, countryCode: COUNTRY_CODE)
    def useCouponRequest = new UseCouponRequest(CODE, 5)

    def "should create coupon successfully when code does not exist"() {
        given:
        def request = new CreateCouponRequest(CODE, 5, COUNTRY_CODE)
        def coupon = new Coupon()
        def expectedResponse = new CouponResponse(1, CODE, Instant.now(), 10, 0, COUNTRY_CODE)

        couponRepository.existsByCode(CODE) >> false
        couponMapper.toEntity(request) >> coupon
        couponMapper.toResponse(coupon) >> expectedResponse

        when:
        def result = service.createCoupon(request)

        then:
        result == expectedResponse
        1 * couponRepository.save(coupon)
    }

    def "should throw CouponAlreadyExistsException when coupon exists"() {
        given:
        def request = new CreateCouponRequest(CODE, 5, COUNTRY_CODE)

        couponRepository.existsByCode(CODE) >> true

        when:
        service.createCoupon(request)

        then:
        thrown(CouponAlreadyExistsException)
    }

    def "should normalize coupon code by trimming whitespace and uppercasing"() {
        given:
        def request = new CreateCouponRequest(rawCode, 5, COUNTRY_CODE)
        def response = new CouponResponse(1, expectedCode, Instant.now(), 10, 0, COUNTRY_CODE)

        couponMapper.toEntity(request) >> coupon
        couponMapper.toResponse(coupon) >> response

        when:
        service.createCoupon(request)

        then:
        1 * couponRepository.existsByCode(expectedCode)

        where:
        rawCode      | expectedCode
        "  test10  " | "TEST10"
        "test10"     | "TEST10"
        "TEST10"     | "TEST10"
        "  TEST10"   | "TEST10"
        "TEST10  "   | "TEST10"
    }

    def "should use coupon successfully and return correct response"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.of(coupon)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, 5) >> false
        couponRepository.useCouponIfAvailable(CODE) >> 1

        when:
        def result = service.useCoupon(useCouponRequest, IP)

        then:
        result.success
        result.code == CODE
        result.countryCode == COUNTRY_CODE
        1 * couponUsageRepository.save({ CouponUsage u ->
            u.coupon == coupon && u.userId == 5
        })
    }

    def "should throw CouponNotFoundException when coupon does not exist"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.empty()

        when:
        service.useCoupon(useCouponRequest, IP)

        then:
        thrown(CouponNotFoundException)
        0 * geolocationService.resolveCountryCode(_)
        0 * couponUsageRepository.save(_)
    }

    def "should throw InvalidCouponCountryException when country does not match"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.of(coupon)
        geolocationService.resolveCountryCode(IP) >> "US"

        when:
        service.useCoupon(useCouponRequest, IP)

        then:
        thrown(InvalidCouponCountryException)
        0 * couponUsageRepository.existsCouponUsageByCouponAndUserId(_, _)
        0 * couponRepository.useCouponIfAvailable(_)
        0 * couponUsageRepository.save(_)
    }

    def "should throw CouponAlreadyUsedException when user already used the coupon"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.of(coupon)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, 5) >> true

        when:
        service.useCoupon(useCouponRequest, IP)

        then:
        thrown(CouponAlreadyUsedException)
        0 * couponRepository.useCouponIfAvailable(_)
        0 * couponUsageRepository.save(_)
    }

    def "should throw CouponLimitExceededException when no uses left"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.of(coupon)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, 5) >> false
        couponRepository.useCouponIfAvailable(CODE) >> 0

        when:
        service.useCoupon(useCouponRequest, IP)

        then:
        thrown(CouponLimitExceededException)
        0 * couponUsageRepository.save(_)
    }

    def "should save coupon usage with correct coupon and userId"() {
        given:
        couponRepository.findByCode(CODE) >> Optional.of(coupon)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponUsageRepository.existsCouponUsageByCouponAndUserId(coupon, 5) >> false
        couponRepository.useCouponIfAvailable(CODE) >> 1

        when:
        service.useCoupon(useCouponRequest, IP)

        then:
        1 * couponUsageRepository.save({ CouponUsage u ->
            u.coupon == coupon &&
                    u.userId == 5
        })
    }

    def "should accept valid country code"() {
        given:
        def request = new CreateCouponRequest(CODE, 5, input)
        def response = new CouponResponse(1, CODE, Instant.now(), 10, 0, expected)

        couponMapper.toEntity(request) >> coupon
        couponMapper.toResponse(coupon) >> response

        when:
        def result = service.createCoupon(request)

        then:
        noExceptionThrown()
        result.countryCode == expected

        where:
        input || expected
        "PL"  || "PL"
        "dE"  || "DE"
        "Us"  || "US"
    }

    def "should throw InvalidCountryCodeException when invalid country code"() {
        given:
        def request = new CreateCouponRequest(CODE, 5, input)

        when:
        service.createCoupon(request)

        then:
        thrown(InvalidCountryCodeException)
        0 * couponRepository._
        0 * couponMapper._

        where:
        input << [
                "ww",
                "wV",
                "KX",
                "Uu"
        ]
    }
}
