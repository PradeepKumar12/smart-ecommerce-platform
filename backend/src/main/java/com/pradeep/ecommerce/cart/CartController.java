package com.pradeep.ecommerce.cart;

import java.security.Principal;

import javax.validation.Valid;

import com.pradeep.ecommerce.common.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> view(Principal principal) {
        return ResponseEntity.ok(ApiResponse.success(cartService.view(principal)));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> add(Principal principal,
                                                         @Valid @RequestBody CartRequest request) {
        return ResponseEntity.ok(ApiResponse.success(cartService.add(principal, request)));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateQuantity(
            Principal principal,
            @PathVariable Long productId,
            @Valid @RequestBody QuantityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                cartService.updateQuantity(principal, productId, request)));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<CartResponse>> remove(Principal principal,
                                                            @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(cartService.remove(principal, productId)));
    }
}
