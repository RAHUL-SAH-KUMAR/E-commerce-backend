package com.ecommerce.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentIntentResponse {
    private Long orderId;
    private String provider;
    private String providerOrderId;
    private String clientSecret; // Stripe: PaymentIntent client_secret; Razorpay: order id used client-side
    private BigDecimal amount;
    private String currency;
}
