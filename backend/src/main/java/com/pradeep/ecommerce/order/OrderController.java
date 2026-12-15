package com.pradeep.ecommerce.order;

import java.net.URI;
import java.security.Principal;
import java.util.List;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(Principal principal) {
        OrderResponse response = orderService.checkout(principal);
        return ResponseEntity.created(URI.create("/api/orders/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> findHistory(Principal principal) {
        return ResponseEntity.ok(orderService.findHistory(principal));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(Principal principal,
                                                   @PathVariable Long id) {
        return ResponseEntity.ok(orderService.findById(principal, id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateStatus(
            Principal principal,
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusRequest request) {
        return ResponseEntity.ok(orderService.updateStatus(principal, id, request));
    }
}
