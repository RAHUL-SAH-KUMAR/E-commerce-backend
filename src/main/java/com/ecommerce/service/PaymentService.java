package com.ecommerce.service;

import com.ecommerce.dto.PaymentIntentResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.OrderStatus;
import com.ecommerce.entity.Payment;
import com.ecommerce.entity.PaymentStatus;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Wraps Razorpay's Orders API. Flow:
 *  1. POST /api/payment/create -> creates a Razorpay order, returns its id to the frontend
 *  2. Frontend opens Razorpay Checkout with that order id
 *  3. On success, Razorpay calls our /api/payment/webhook with a signed payload
 *  4. We verify the signature server-side (never trust the frontend's "success" callback alone)
 *     and only then mark the order PAID
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    @Value("${razorpay.key-id}")
    private String keyId;

    @Value("${razorpay.key-secret}")
    private String keySecret;

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;


    @Transactional
    public PaymentIntentResponse createPaymentIntent(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found with id: " + orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Order is not in a payable state: " + order.getStatus());
        }

        try {

            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            int amountInPaise = order.getTotalAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .intValueExact();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "order_" + order.getId());

            Payment payment = paymentRepository.findByOrder(order).orElse(null);

            if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new IllegalStateException("Order already paid.");
            }

            if (payment != null &&
                    payment.getProviderOrderId() != null &&
                    payment.getStatus() == PaymentStatus.CREATED) {

                return PaymentIntentResponse.builder()
                        .orderId(order.getId())
                        .provider("RAZORPAY")
                        .providerOrderId(payment.getProviderOrderId())
                        .clientSecret(payment.getProviderOrderId())
                        .amount(payment.getAmount())
                        .currency("INR")
                        .build();
            }

            com.razorpay.Order razorpayOrder = client.orders.create(orderRequest);

            String razorpayOrderId = razorpayOrder.get("id");

            if (payment == null) {
                payment = new Payment();
                payment.setOrder(order);
            }

            payment.setProvider("RAZORPAY");
            payment.setProviderOrderId(razorpayOrderId);
            payment.setAmount(order.getTotalAmount());
            payment.setStatus(PaymentStatus.CREATED);

            paymentRepository.save(payment);

            return PaymentIntentResponse.builder()
                    .orderId(order.getId())
                    .provider("RAZORPAY")
                    .providerOrderId(razorpayOrderId)
                    .clientSecret(razorpayOrderId)
                    .amount(order.getTotalAmount())
                    .currency("INR")
                    .build();

        } catch (Exception e) {

            log.error("Failed to create payment", e);

            throw new IllegalStateException("Razorpay Error: " + e.getMessage(), e);
        }
    }


    /**
     * Called by the frontend immediately after Razorpay Checkout succeeds, carrying the
     * razorpay_payment_id/order_id/signature triple. We verify the HMAC signature ourselves
     * rather than trusting the frontend's word that payment succeeded.
     */
    @Transactional
    public void verifyAndConfirmPayment(String razorpayOrderId,
                                        String razorpayPaymentId,
                                        String razorpaySignature) {

        log.info("========== PAYMENT VERIFY ==========");
        log.info("Razorpay Order ID   : {}", razorpayOrderId);
        log.info("Razorpay Payment ID : {}", razorpayPaymentId);

        Payment payment = paymentRepository.findByProviderOrderId(razorpayOrderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for Razorpay Order ID: " + razorpayOrderId));

        try {

            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", razorpayOrderId);
            options.put("razorpay_payment_id", razorpayPaymentId);
            options.put("razorpay_signature", razorpaySignature);

            Utils.verifyPaymentSignature(options, keySecret);

        } catch (Exception e) {

            log.error("Razorpay signature verification failed", e);

            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);

            throw new IllegalStateException(
                    "Invalid Razorpay Signature", e);
        }

        // Already verified
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.info("Payment already verified for order {}", payment.getOrder().getId());
            return;
        }

        payment.setProviderPaymentId(razorpayPaymentId);
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);

        Order order = payment.getOrder();

        if (order.getStatus() != OrderStatus.PAID) {
            order.setStatus(OrderStatus.PAID);
            orderRepository.save(order);
        }

        log.info("Payment verified successfully for order {}", order.getId());
    }
    /**
     * Server-to-server webhook (configure this URL in the Razorpay dashboard). This is the
     * authoritative confirmation path - the frontend callback above is a convenience for
     * fast UI feedback, but the webhook is what you'd rely on if the browser tab closes
     * mid-payment.
     */
    @Transactional
    public void handleWebhook(String payload, String signatureHeader) {
        try {
            boolean valid = Utils.verifyWebhookSignature(payload, signatureHeader, webhookSecret);
            if (!valid) {
                log.warn("Rejected webhook: invalid signature");
                throw new IllegalStateException("Invalid webhook signature");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Webhook signature verification failed");
        }

        JSONObject event = new JSONObject(payload);
        String eventType = event.getString("event");

        if ("payment.captured".equals(eventType)) {
            JSONObject paymentEntity = event.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
            String razorpayOrderId = paymentEntity.getString("order_id");
            String razorpayPaymentId = paymentEntity.getString("id");

            paymentRepository.findByProviderOrderId(razorpayOrderId).ifPresent(payment -> {
                if (payment.getStatus() != PaymentStatus.SUCCESS) {
                    payment.setProviderPaymentId(razorpayPaymentId);
                    payment.setStatus(PaymentStatus.SUCCESS);
                    paymentRepository.save(payment);

                    Order order = payment.getOrder();
                    order.setStatus(OrderStatus.PAID);
                    orderRepository.save(order);
                    log.info("Webhook confirmed payment for order {}", order.getId());
                }
            });
        } else if ("payment.failed".equals(eventType)) {
            JSONObject paymentEntity = event.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
            String razorpayOrderId = paymentEntity.getString("order_id");

            paymentRepository.findByProviderOrderId(razorpayOrderId).ifPresent(payment -> {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
            });
        }
    }
}
