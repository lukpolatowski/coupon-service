package org.example.couponservice.service

import org.example.couponservice.dto.CreateCouponRequest
import org.example.couponservice.dto.UseCouponRequest
import org.example.couponservice.exception.*
import org.example.couponservice.repository.CouponRepository
import org.example.couponservice.repository.CouponUsageRepository
import org.spockframework.spring.SpringBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@SpringBootTest
@ActiveProfiles("test")
class CouponServiceIntegrationSpec extends Specification {

    @Autowired
    CouponService couponService
    @Autowired
    CouponRepository couponRepository
    @Autowired
    CouponUsageRepository couponUsageRepository
    @SpringBean
    GeolocationService geolocationService = Mock()

    def cleanup() {
        couponUsageRepository.deleteAll()
        couponRepository.deleteAll()
    }

    def CODE = "TEST10"
    def IP = "111.11.11.11"
    def COUNTRY_CODE = "PL"

    def createCouponRequest = new CreateCouponRequest(CODE, 5, COUNTRY_CODE)
    def useCouponRequest = new UseCouponRequest(CODE, 5)

    def "should create coupon and persist it in database"() {
        when:
        def response = couponService.createCoupon(createCouponRequest)

        then:
        response.code == CODE
        couponRepository.existsByCode(CODE)
    }

    def "should normalize code to uppercase when creating coupon"() {
        when:
        couponService.createCoupon(createCouponRequest)

        then:
        couponRepository.existsByCode(CODE)
        !couponRepository.existsByCode("  test10  ")
    }

    def "should throw InvalidCountryCodeException when country code does not exist"() {
        when:
        couponService.createCoupon(new CreateCouponRequest(CODE, 10, "Uu"))

        then:
        thrown(InvalidCountryCodeException)
        !couponRepository.existsByCode(CODE)
    }

    def "should throw CouponAlreadyExistsException when coupon with same code already exists"() {
        given:
        couponService.createCoupon(createCouponRequest)

        when:
        couponService.createCoupon(new CreateCouponRequest(CODE, 10, "US"))

        then:
        thrown(CouponAlreadyExistsException)
        couponRepository.findAll().size() == 1
    }

    def "should use coupon and persist usage in database"() {
        given:
        couponService.createCoupon(createCouponRequest)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE

        when:
        def response = couponService.useCoupon(useCouponRequest, IP)

        then:
        response.success
        response.code == CODE
        response.countryCode == COUNTRY_CODE
        couponUsageRepository.findAll().size() == 1
    }

    def "should increment current uses after coupon is used"() {
        given:
        couponService.createCoupon(createCouponRequest)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE

        when:
        couponService.useCoupon(useCouponRequest, IP)

        then:
        def coupon = couponRepository.findByCode(CODE).get()
        coupon.currentUses == 1
    }

    def "should throw CouponNotFoundException when coupon does not exist"() {
        when:
        couponService.useCoupon(useCouponRequest, IP)

        then:
        thrown(CouponNotFoundException)
    }

    def "should throw InvalidCouponCountryException when country does not match"() {
        given:
        couponService.createCoupon(createCouponRequest)
        geolocationService.resolveCountryCode(IP) >> "US"

        when:
        couponService.useCoupon(useCouponRequest, IP)

        then:
        thrown(InvalidCouponCountryException)
        couponUsageRepository.findAll().size() == 0
    }

    def "should throw CouponAlreadyUsedException when user already used the coupon"() {
        given:
        couponService.createCoupon(createCouponRequest)
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponService.useCoupon(useCouponRequest, IP)

        when:
        couponService.useCoupon(useCouponRequest, IP)

        then:
        thrown(CouponAlreadyUsedException)
        couponUsageRepository.findAll().size() == 1
    }

    def "should throw CouponLimitExceededException when current uses is equal to max uses"() {
        given:
        couponService.createCoupon(new CreateCouponRequest("TEST10", 1, "PL"))
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE
        couponService.useCoupon(useCouponRequest, IP)

        when:
        couponService.useCoupon(new UseCouponRequest(CODE, 8), IP)

        then:
        thrown(CouponLimitExceededException)
    }

    def "should not allow race condition when using coupon concurrently"() {
        given:
        couponService.createCoupon(new CreateCouponRequest(CODE, 1, COUNTRY_CODE))
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE

        def threads = 5
        def executor = Executors.newFixedThreadPool(threads)
        def successes = new AtomicInteger(0)

        when:
        def latch = new CountDownLatch(1)
        def futures = (1..threads).collect { i ->
            executor.submit {
                latch.await()
                try {
                    couponService.useCoupon(new UseCouponRequest(CODE, i.toLong()), IP)
                    successes.incrementAndGet()
                } catch (Exception e) {
                }
            }
        }

        latch.countDown()
        futures.each { it.get() }
        executor.shutdown()

        then:
        successes.get() == 1
        def coupon = couponRepository.findByCode(CODE).get()
        couponUsageRepository.findAll().size() == 1
        coupon.currentUses == 1
    }

    def "should not allow same user to use coupon twice concurrently"() {
        given:
        couponService.createCoupon(new CreateCouponRequest(CODE, 10, COUNTRY_CODE))
        geolocationService.resolveCountryCode(IP) >> COUNTRY_CODE

        def threads = 5
        def executor = Executors.newFixedThreadPool(threads)
        def successes = new AtomicInteger(0)
        def userId = 5

        when:
        def latch = new CountDownLatch(1)
        def futures = (1..threads).collect {
            executor.submit {
                latch.await()
                try {
                    couponService.useCoupon(new UseCouponRequest(CODE, userId), IP)
                    successes.incrementAndGet()
                } catch (Exception e) {
                }
            }
        }

        latch.countDown()
        futures.each { it.get() }
        executor.shutdown()

        then:
        successes.get() == 1
        couponUsageRepository.findAll().size() == 1
    }

    def "should not allow creating coupon with same code concurrently"() {
        given:
        def threads = 5
        def executor = Executors.newFixedThreadPool(threads)
        def successes = new AtomicInteger(0)

        when:
        def latch = new CountDownLatch(1)
        def futures = (1..threads).collect {
            executor.submit {
                latch.await()
                try {
                    couponService.createCoupon(new CreateCouponRequest(CODE, 5, COUNTRY_CODE))
                    successes.incrementAndGet()
                } catch (Exception e) {
                }
            }
        }

        latch.countDown()
        futures.each { it.get() }
        executor.shutdown()

        then:
        successes.get() == 1
        couponRepository.findAll().size() == 1
    }
}
