package org.example.couponservice.mapper;

import org.example.couponservice.dto.CouponResponse;
import org.example.couponservice.dto.CreateCouponRequest;
import org.example.couponservice.model.Coupon;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CouponMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "currentUses", ignore = true)
    Coupon toEntity(CreateCouponRequest dto);

    CouponResponse toResponse(Coupon coupon);
}
