package com.ecommerce.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType discountType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue; // percentage (0-100) or flat amount depending on type

    private BigDecimal minOrderAmount;

    private BigDecimal maxDiscountAmount; // caps a PERCENTAGE discount, optional

    @Column(nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    @Builder.Default
    private Integer usageLimit = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer timesUsed = 0;

    @Builder.Default
    private boolean active = true;

    public boolean isValidNow() {
        return active
                && LocalDateTime.now().isBefore(expiryDate)
                && timesUsed < usageLimit;
    }
}
