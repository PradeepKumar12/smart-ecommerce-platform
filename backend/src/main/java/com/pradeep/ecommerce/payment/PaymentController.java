package com.pradeep.ecommerce.payment;

import java.security.Principal;

import javax.validation.Valid;

import com.pradeep.ecommerce.common.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponse>> initiate(
            Principal principal,
            @RequestHeader(name = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody PaymentRequest request) {
        request.setIdempotencyKey(IdempotencyKey.resolve(key, request.getIdempotencyKey()));
        return ResponseEntity.ok(ApiResponse.success(paymentService.initiate(principal, request)));
    }

    @PostMapping("/{orderId}/retry")
    public ResponseEntity<ApiResponse<PaymentResponse>> retry(
            Principal principal,
            @PathVariable Long orderId,
            @RequestHeader(name = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody PaymentActionRequest request) {
        request.setIdempotencyKey(IdempotencyKey.resolve(key, request.getIdempotencyKey()));
        return ResponseEntity.ok(ApiResponse.success(paymentService.retry(principal, orderId, request)));
    }

    @PostMapping("/{orderId}/refund")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(
            Principal principal,
            @PathVariable Long orderId,
            @RequestHeader(name = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody(required = false) RefundRequest request) {
        if (request == null) {
            request = new RefundRequest();
        }
        request.setIdempotencyKey(IdempotencyKey.resolve(key, request.getIdempotencyKey()));
        return ResponseEntity.ok(ApiResponse.success(paymentService.refund(principal, orderId, request)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<PaymentResponse>> findByOrderId(
            Principal principal,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.findByOrderId(principal, orderId)));
    }
}
