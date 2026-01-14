package com.example.coupon.presentation.controller;

import com.example.coupon.application.dto.CouponResponse;
import com.example.coupon.application.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @GetMapping("/member/{memberId}")
    public ResponseEntity<List<CouponResponse>> getMemberCoupons(@PathVariable Long memberId) {
        List<CouponResponse> responses = couponService.getMemberCoupons(memberId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CouponResponse> getCoupon(@PathVariable Long id) {
        CouponResponse response = couponService.getCoupon(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/use")
    public ResponseEntity<Void> useCoupon(@PathVariable Long id) {
        couponService.useCoupon(id);
        return ResponseEntity.ok().build();
    }
}

