package com.ecommerce.service;

import com.ecommerce.entity.Coupon;
import com.ecommerce.entity.DiscountType;
import com.ecommerce.repository.CouponRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock private CouponRepository couponRepository;

    @InjectMocks
    private CouponService couponService;

    @Test
    void calculateDiscount_appliesPercentage_cappedByMaxDiscount() {
        Coupon coupon = Coupon.builder()
                .code("SAVE20").discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(20))
                .maxDiscountAmount(BigDecimal.valueOf(100))
                .expiryDate(LocalDateTime.now().plusDays(1))
                .usageLimit(100).timesUsed(0).active(true)
                .build();
        when(couponRepository.findByCodeIgnoreCase("SAVE20")).thenReturn(Optional.of(coupon));

        // 20% of 1000 = 200, but capped at 100
        BigDecimal discount = couponService.calculateDiscount("SAVE20", BigDecimal.valueOf(1000));

        assertThat(discount).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void calculateDiscount_appliesFlatAmount() {
        Coupon coupon = Coupon.builder()
                .code("FLAT50").discountType(DiscountType.FLAT)
                .discountValue(BigDecimal.valueOf(50))
                .expiryDate(LocalDateTime.now().plusDays(1))
                .usageLimit(100).timesUsed(0).active(true)
                .build();
        when(couponRepository.findByCodeIgnoreCase("FLAT50")).thenReturn(Optional.of(coupon));

        BigDecimal discount = couponService.calculateDiscount("FLAT50", BigDecimal.valueOf(500));

        assertThat(discount).isEqualByComparingTo(BigDecimal.valueOf(50));
    }

    @Test
    void calculateDiscount_throws_whenExpired() {
        Coupon expired = Coupon.builder()
                .code("OLD10").discountType(DiscountType.FLAT)
                .discountValue(BigDecimal.TEN)
                .expiryDate(LocalDateTime.now().minusDays(1))
                .usageLimit(100).timesUsed(0).active(true)
                .build();
        when(couponRepository.findByCodeIgnoreCase("OLD10")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> couponService.calculateDiscount("OLD10", BigDecimal.valueOf(100)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calculateDiscount_throws_whenBelowMinOrderAmount() {
        Coupon coupon = Coupon.builder()
                .code("BIG100").discountType(DiscountType.FLAT)
                .discountValue(BigDecimal.valueOf(20))
                .minOrderAmount(BigDecimal.valueOf(500))
                .expiryDate(LocalDateTime.now().plusDays(1))
                .usageLimit(100).timesUsed(0).active(true)
                .build();
        when(couponRepository.findByCodeIgnoreCase("BIG100")).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> couponService.calculateDiscount("BIG100", BigDecimal.valueOf(200)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calculateDiscount_neverExceedsOrderSubtotal() {
        Coupon coupon = Coupon.builder()
                .code("HUGE").discountType(DiscountType.FLAT)
                .discountValue(BigDecimal.valueOf(1000)) // bigger than the order
                .expiryDate(LocalDateTime.now().plusDays(1))
                .usageLimit(100).timesUsed(0).active(true)
                .build();
        when(couponRepository.findByCodeIgnoreCase("HUGE")).thenReturn(Optional.of(coupon));

        BigDecimal discount = couponService.calculateDiscount("HUGE", BigDecimal.valueOf(300));

        assertThat(discount).isEqualByComparingTo(BigDecimal.valueOf(300));
    }
}
