package com.pradeep.ecommerce.payment;

import java.security.Principal;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> initiate(
            Principal principal,
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.initiate(principal, request));
    }

    @PostMapping("/{orderId}/retry")
    public ResponseEntity<PaymentResponse> retry(
            Principal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody PaymentActionRequest request) {
        return ResponseEntity.ok(paymentService.retry(principal, orderId, request));
    }

    @PostMapping("/{orderId}/refund")
    public ResponseEntity<PaymentResponse> refund(
            Principal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody RefundRequest request) {
        return ResponseEntity.ok(paymentService.refund(principal, orderId, request));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<PaymentResponse> findByOrderId(
            Principal principal,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.findByOrderId(principal, orderId));
    }
}
