package org.serwin.auth_server.exception;

import com.stripe.exception.StripeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
@Slf4j
public class BillingExceptionHandler {

    @ExceptionHandler(BillingException.class)
    ResponseEntity<Map<String, String>> handleBilling(BillingException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(StripeException.class)
    ResponseEntity<Map<String, String>> handleStripe(StripeException e) {
        log.error("Stripe error: code={} requestId={} msg={}", e.getCode(), e.getRequestId(), e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("message", "Payment provider error. Please try again."));
    }
}