package com.ecommerce.controller;

import com.ecommerce.dto.request.CartRequest;
import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.dto.response.CartItemResponse;
import com.ecommerce.service.CartService;
import com.ecommerce.service.CartItemService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
public class CartController {

    private final CartService cartService;
    private final CartItemService cartItemService;

    public CartController(CartService cartService,
                          CartItemService cartItemService) {
        this.cartService = cartService;
        this.cartItemService = cartItemService;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getMyCart() {
        return ResponseEntity.ok(cartService.getMyCart());
    }

    @GetMapping("/summary")
    public ResponseEntity<CartResponse> getCartSummary() {
        return ResponseEntity.ok(cartService.getCartSummary());
    }

    @PostMapping
    public ResponseEntity<CartResponse> addToCart(
            @Valid @RequestBody CartRequest cartRequest) {
        return ResponseEntity.ok(cartService.addToCart(cartRequest));
    }

    @PostMapping("/items")
    public ResponseEntity<CartItemResponse> addCartItem(
            @Valid @RequestBody CartItemRequest cartItemRequest) {
        CartItemResponse item = cartItemService.addCartItem(cartItemRequest);
        return ResponseEntity.status(201).body(item);
    }

    @GetMapping("/items")
    public ResponseEntity<List<CartItemResponse>> getCartItems() {
        return ResponseEntity.ok(cartItemService.getCartItems());
    }

    @GetMapping("/items/{cartItemId}")
    public ResponseEntity<CartItemResponse> getCartItemById(
            @PathVariable Long cartItemId) {
        return ResponseEntity.ok(
                cartItemService.getCartItemById(cartItemId));
    }

    @PutMapping("/items/{cartItemId}")
    public ResponseEntity<CartResponse> updateCartItem(
            @PathVariable Long cartItemId,
            @Valid @RequestBody CartItemRequest cartItemRequest) {
            cartItemService.updateCartItem(
                    cartItemId, cartItemRequest.getQuantity());
            return ResponseEntity.ok(cartService.getMyCart());
    }

    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<CartResponse> removeFromCart(
            @PathVariable Long cartItemId) {
        cartItemService.removeCartItem(cartItemId);
        return ResponseEntity.ok(cartService.getMyCart());
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart() {
        cartService.clearCart();
        return ResponseEntity.noContent().build();
    }
}
