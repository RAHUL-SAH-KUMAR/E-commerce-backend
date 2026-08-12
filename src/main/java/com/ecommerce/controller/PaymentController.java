package com.ecommerce.controller;

import com.ecommerce.dto.PaymentIntentResponse;
import com.ecommerce.dto.PaymentVerifyRequest;
import com.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@Tag(name = "Payment", description = "Razorpay payment flow")
public class PaymentController {

    private final PaymentService paymentService;

    /** Step 1: frontend calls this after checkout creates a PENDING order. */
    @PostMapping("/{orderId}")
    public ResponseEntity<PaymentIntentResponse> createPaymentIntent(@PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.createPaymentIntent(orderId));
    }

    /** Step 2: frontend calls this right after Razorpay Checkout's success callback fires. */
    @PostMapping("/verify")
    public ResponseEntity<Void> verify(@RequestBody PaymentVerifyRequest request) {

        System.out.println("Order ID      : " + request.getRazorpayOrderId());
        System.out.println("Payment ID    : " + request.getRazorpayPaymentId());
        System.out.println("Signature     : " + request.getRazorpaySignature());

        paymentService.verifyAndConfirmPayment(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature());

        return ResponseEntity.ok().build();
    }

    /** Step 3 (authoritative): Razorpay calls this server-to-server. No JWT - verified by signature instead. */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody String payload,
                                         @RequestHeader("X-Razorpay-Signature") String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
