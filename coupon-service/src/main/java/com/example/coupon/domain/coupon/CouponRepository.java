package com.example.coupon.domain.coupon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    List<Coupon> findByMemberId(Long memberId);
    Optional<Coupon> findByCouponCode(String couponCode);
    boolean existsByCouponCode(String couponCode);
}

