package com.pradeep.ecommerce.seller;

import java.net.URI;
import java.security.Principal;
import java.util.List;

import javax.validation.Valid;

import com.pradeep.ecommerce.common.ApiResponse;
import com.pradeep.ecommerce.product.CreateProductRequest;
import com.pradeep.ecommerce.product.UpdateProductRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seller")
@SecurityRequirement(name = "bearerAuth")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> register(
            @Valid @RequestBody SellerRegisterRequest request) {
        SellerProfileResponse response = sellerService.register(request);
        return ResponseEntity.created(URI.create("/api/seller/profile"))
                .body(ApiResponse.success(response));
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> getProfile(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getProfile(principal)));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> updateProfile(
            Principal principal, @Valid @RequestBody SellerProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.updateProfile(principal, request)));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<SellerProductResponse>>> findProducts(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.findProducts(principal)));
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<ApiResponse<SellerProductResponse>> findProduct(
            Principal principal, @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(
                sellerService.findProduct(principal, productId)));
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<SellerProductResponse>> createProduct(
            Principal principal, @Valid @RequestBody CreateProductRequest request) {
        SellerProductResponse response = sellerService.createProduct(principal, request);
        return ResponseEntity.created(URI.create("/api/seller/products/" + response.getId()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/products/{productId}")
    public ResponseEntity<ApiResponse<SellerProductResponse>> updateProduct(
            Principal principal, @PathVariable Long productId,
            @Valid @RequestBody UpdateProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                sellerService.updateProduct(principal, productId, request)));
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(Principal principal, @PathVariable Long productId) {
        sellerService.deleteProduct(principal, productId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/inventory/{productId}")
    public ResponseEntity<ApiResponse<SellerProductResponse>> updateStock(
            Principal principal, @PathVariable Long productId,
            @Valid @RequestBody StockUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                sellerService.updateStock(principal, productId, request)));
    }

    @GetMapping("/inventory/low-stock")
    public ResponseEntity<ApiResponse<List<SellerProductResponse>>> lowStock(
            Principal principal, @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(ApiResponse.success(
                sellerService.findLowStock(principal, threshold)));
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<List<SellerOrderResponse>>> findOrders(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.findOrders(principal)));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<ApiResponse<SellerOrderResponse>> findOrder(
            Principal principal, @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.findOrder(principal, orderId)));
    }

    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<SellerSalesResponse>> getSales(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getSales(principal)));
    }

    @GetMapping("/earnings")
    public ResponseEntity<ApiResponse<SellerEarningsResponse>> getEarnings(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getEarnings(principal)));
    }
}
