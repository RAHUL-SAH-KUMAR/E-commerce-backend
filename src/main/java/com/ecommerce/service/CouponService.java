package com.ecommerce.service;

import com.ecommerce.dto.CouponRequest;
import com.ecommerce.dto.CouponResponse;
import com.ecommerce.entity.Coupon;
import com.ecommerce.entity.DiscountType;
import com.ecommerce.exception.DuplicateResourceException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponResponse create(CouponRequest request) {
        couponRepository.findByCodeIgnoreCase(request.getCode()).ifPresent(c -> {
            throw new DuplicateResourceException("Coupon code '" + request.getCode() + "' already exists");
        });

        Coupon coupon = Coupon.builder()
                .code(request.getCode().toUpperCase())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minOrderAmount(request.getMinOrderAmount())
                .maxDiscountAmount(request.getMaxDiscountAmount())
                .expiryDate(request.getExpiryDate())
                .usageLimit(request.getUsageLimit())
                .build();

        return toResponse(couponRepository.save(coupon));
    }

    public List<CouponResponse> getAll() {
        return couponRepository.findAll().stream().map(this::toResponse).toList();
    }

    public void deactivate(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found with id: " + id));
        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    /**
     * Validates the coupon against the order subtotal and returns the discount amount
     * to subtract. Does NOT increment usage - caller must call markUsed() only after
     * the order is successfully persisted (so a failed checkout doesn't burn a use).
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateDiscount(String code, BigDecimal orderSubtotal) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid coupon code"));

        if (!coupon.isValidNow()) {
            throw new IllegalStateException("Coupon '" + code + "' is expired, inactive, or has reached its usage limit");
        }

        if (coupon.getMinOrderAmount() != null && orderSubtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalStateException("Order must be at least " + coupon.getMinOrderAmount() + " to use this coupon");
        }

        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderSubtotal.multiply(coupon.getDiscountValue()).divide(BigDecimal.valueOf(100));
            if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = coupon.getDiscountValue();
        }

        // Never let the discount exceed the order total
        return discount.min(orderSubtotal);
    }

    @Transactional
    public void markUsed(String code) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid coupon code"));
        coupon.setTimesUsed(coupon.getTimesUsed() + 1);
        couponRepository.save(coupon);
    }

    private CouponResponse toResponse(Coupon c) {
        return CouponResponse.builder()
                .id(c.getId())
                .code(c.getCode())
                .discountType(c.getDiscountType())
                .discountValue(c.getDiscountValue())
                .minOrderAmount(c.getMinOrderAmount())
                .maxDiscountAmount(c.getMaxDiscountAmount())
                .expiryDate(c.getExpiryDate())
                .usageLimit(c.getUsageLimit())
                .timesUsed(c.getTimesUsed())
                .active(c.isActive())
                .build();
    }
}
