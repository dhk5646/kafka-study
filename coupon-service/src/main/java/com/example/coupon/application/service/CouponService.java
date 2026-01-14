package com.example.coupon.application.service;

import com.example.coupon.domain.coupon.Coupon;
import com.example.coupon.domain.coupon.CouponRepository;
import com.example.coupon.domain.coupon.CouponStatus;
import com.example.coupon.application.dto.CouponResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    @Transactional
    public CouponResponse createWelcomeCoupon(Long memberId, String memberName) {
        // 웰컴 쿠폰 생성
        String couponCode = "WELCOME-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Coupon coupon = Coupon.builder()
            .memberId(memberId)
            .couponCode(couponCode)
            .couponName("신규 가입 환영 쿠폰")
            .discountAmount(10000)
            .status(CouponStatus.AVAILABLE)
            .build();

        Coupon savedCoupon = couponRepository.save(coupon);
        log.info("웰컴 쿠폰 생성 완료: memberId={}, couponCode={}", memberId, couponCode);

        return CouponResponse.from(savedCoupon);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> getMemberCoupons(Long memberId) {
        return couponRepository.findByMemberId(memberId).stream()
            .map(CouponResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public CouponResponse getCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("쿠폰을 찾을 수 없습니다: " + id));
        return CouponResponse.from(coupon);
    }

    @Transactional
    public void useCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("쿠폰을 찾을 수 없습니다: " + id));

        coupon.use();
        couponRepository.save(coupon);
        log.info("쿠폰 사용 완료: id={}, couponCode={}", id, coupon.getCouponCode());
    }
}

