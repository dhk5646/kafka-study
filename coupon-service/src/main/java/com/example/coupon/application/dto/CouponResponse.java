package com.example.coupon.application.dto;

import com.example.coupon.domain.coupon.Coupon;
import com.example.coupon.domain.coupon.CouponStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CouponResponse {
    private Long id;
    private Long memberId;
    private String couponCode;
    private String couponName;
    private Integer discountAmount;
    private CouponStatus status;
    private LocalDateTime createdAt;

    public static CouponResponse from(Coupon coupon) {
        return CouponResponse.builder()
            .id(coupon.getId())
            .memberId(coupon.getMemberId())
            .couponCode(coupon.getCouponCode())
            .couponName(coupon.getCouponName())
            .discountAmount(coupon.getDiscountAmount())
            .status(coupon.getStatus())
            .createdAt(coupon.getCreatedAt())
            .build();
    }
}

