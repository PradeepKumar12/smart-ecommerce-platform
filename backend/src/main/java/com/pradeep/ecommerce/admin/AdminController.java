package com.pradeep.ecommerce.admin;

import java.security.Principal;
import java.time.LocalDate;

import javax.validation.Valid;

import com.pradeep.ecommerce.common.ApiResponse;
import com.pradeep.ecommerce.order.OrderResponse;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.payment.PaymentMapper;
import com.pradeep.ecommerce.payment.PaymentOperation;
import com.pradeep.ecommerce.payment.PaymentResponse;
import com.pradeep.ecommerce.payment.PaymentService;
import com.pradeep.ecommerce.payment.PaymentStatus;
import com.pradeep.ecommerce.payment.IdempotencyKey;
import com.pradeep.ecommerce.payment.RefundRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final AdminService adminService;
    private final PaymentService paymentService;
    private final PaymentMapper paymentMapper;

    public AdminController(AdminService adminService,
                           PaymentService paymentService,
                           PaymentMapper paymentMapper) {
        this.adminService = adminService;
        this.paymentService = paymentService;
        this.paymentMapper = paymentMapper;
    }

    @GetMapping("/customers")
    public ResponseEntity<ApiResponse<AdminPageResponse<AdminUserResponse>>> listCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listCustomers(page, size)));
    }

    @GetMapping("/customers/{userId}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getCustomer(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getCustomer(userId)));
    }

    @PutMapping("/customers/{userId}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> setCustomerEnabled(
            Principal principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.setCustomerEnabled(principal, userId, request)));
    }

    @GetMapping("/sellers")
    public ResponseEntity<ApiResponse<AdminPageResponse<AdminSellerResponse>>> listSellers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listSellers(page, size)));
    }

    @GetMapping("/sellers/{userId}")
    public ResponseEntity<ApiResponse<AdminSellerResponse>> getSeller(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getSeller(userId)));
    }

    @PutMapping("/sellers/{userId}/status")
    public ResponseEntity<ApiResponse<AdminSellerResponse>> setSellerStatus(
            Principal principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.setSellerStatus(principal, userId, request)));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<AdminPageResponse<AdminProductResponse>>> listProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listProducts(page, size)));
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<ApiResponse<AdminProductResponse>> getProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getProduct(productId)));
    }

    @PutMapping("/products/{productId}/status")
    public ResponseEntity<ApiResponse<AdminProductResponse>> setProductActive(
            Principal principal,
            @PathVariable Long productId,
            @Valid @RequestBody AdminStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.setProductActive(principal, productId, request)));
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(Principal principal,
                                              @PathVariable Long productId) {
        adminService.deleteProduct(principal, productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<AdminPageResponse<OrderResponse>>> listOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.listOrders(page, size, status, from, to)));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getOrder(orderId)));
    }

    @GetMapping("/inventory/low-stock")
    public ResponseEntity<ApiResponse<AdminPageResponse<AdminProductResponse>>> lowStock(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.listLowStock(page, size, threshold)));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<AdminPageResponse<PaymentResponse>>> listPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) PaymentOperation operation,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                adminService.listPayments(page, size, status, operation, from, to, paymentMapper)));
    }

    @PostMapping("/payments/{orderId}/refund")
    public ResponseEntity<ApiResponse<PaymentResponse>> refund(
            Principal principal,
            @PathVariable Long orderId,
            @RequestHeader(name = "Idempotency-Key", required = false) String headerKey,
            @Valid @RequestBody(required = false) RefundRequest body) {
        RefundRequest request = body == null ? new RefundRequest() : body;
        request.setIdempotencyKey(IdempotencyKey.resolve(headerKey, request.getIdempotencyKey()));
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.refund(principal, orderId, request)));
    }

    @GetMapping("/reports/sales")
    public ResponseEntity<ApiResponse<AdminSalesResponse>> platformSales() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getPlatformSales()));
    }
}
