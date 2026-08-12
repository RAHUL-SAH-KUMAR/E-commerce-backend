package com.ecommerce.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RazorpayConfigChecker {

    @Value("${razorpay.key-id}")
    private String keyId;

    @PostConstruct
    public void init() {
        log.info("================================");
        log.info("Razorpay Key Loaded: {}", keyId);
        log.info("================================");
    }
}
