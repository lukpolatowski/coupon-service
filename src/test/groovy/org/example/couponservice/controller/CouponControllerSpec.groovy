package org.example.couponservice.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.example.couponservice.dto.CouponResponse
import org.example.couponservice.dto.CreateCouponRequest
import org.example.couponservice.dto.UseCouponRequest
import org.example.couponservice.dto.UseCouponResponse
import org.example.couponservice.service.CouponService
import org.spockframework.spring.SpringBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import spock.lang.Specification

import java.time.Instant

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(CouponController)
class CouponControllerSpec extends Specification {

    @Autowired
    MockMvc mockMvc

    @SpringBean
    CouponService couponService = Mock()

    ObjectMapper objectMapper = new ObjectMapper()

    def "should create coupon and return 201"() {
        given:
        def request = new CreateCouponRequest("TEST10", 10, "PL")
        def response = new CouponResponse(1L, "TEST10", Instant.now(), 10, 0, "PL")

        couponService.createCoupon(_ as CreateCouponRequest) >> response

        when:
        def result = mockMvc.perform(post("/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))

        then:
        result.andExpect(status().isCreated())
                .andExpect(jsonPath('$.code').value("TEST10"))
                .andExpect(jsonPath('$.maxUses').value(10))
                .andExpect(jsonPath('$.countryCode').value("PL"))
    }

    def "should return 400 with validation errors map when create coupon request is invalid"() {
        given:
        def request = new CreateCouponRequest("", 0, "X")

        when:
        def result = mockMvc.perform(post("/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))

        then:
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.message').value("Validation failed"))
                .andExpect(jsonPath('$.errors.code').exists())
                .andExpect(jsonPath('$.errors.countryCode').exists())
    }


    def "should use coupon and return 200"() {
        given:
        def request = new UseCouponRequest("TEST10", 5)
        def response = UseCouponResponse.builder()
                .success(true)
                .code("TEST10")
                .countryCode("PL")
                .build()

        couponService.useCoupon(_ as UseCouponRequest, _ as String) >> response

        when:
        def result = mockMvc.perform(post("/coupons/use")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.success').value(true))
                .andExpect(jsonPath('$.code').value("TEST10"))
                .andExpect(jsonPath('$.countryCode').value("PL"))
    }

    def "should return 400 when use coupon request is invalid"() {
        given:
        def request = new UseCouponRequest("", null)

        when:
        def result = mockMvc.perform(post("/coupons/use")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))

        then:
        result.andExpect(status().isBadRequest())
    }
}
