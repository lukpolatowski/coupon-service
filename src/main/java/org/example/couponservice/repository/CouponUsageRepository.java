package org.example.couponservice.repository;

import org.example.couponservice.model.Coupon;
import org.example.couponservice.model.CouponUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponUsageRepository extends JpaRepository<CouponUsage, Long> {

    boolean existsCouponUsageByCouponAndUserId(Coupon coupon, Long userId);
}
