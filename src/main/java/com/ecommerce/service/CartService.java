package com.ecommerce.service;

import com.ecommerce.dto.request.CartRequest;
import com.ecommerce.dto.response.CartItemResponse;
import com.ecommerce.dto.response.CartResponse;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.CartItem;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CartItemRepository;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public CartResponse getMyCart() {
        return buildCartResponse(getOrCreateCart());
    }

    public CartResponse addToCart(CartRequest cartRequest) {
        Cart cart = getOrCreateCart();
        Product product = productRepository.findById(cartRequest.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product with id " + cartRequest.getProductId() + " not found!"));

        validateProductAndQuantity(product, cartRequest.getQuantity());

        Optional<CartItem> existingItem = cartItemRepository.findByCartIdAndProductId(
                cart.getId(), product.getId());

        CartItem cartItem;
        if (existingItem.isPresent()) {
            cartItem = existingItem.get();
            int newQuantity = cartItem.getQuantity() + cartRequest.getQuantity();
            validateProductAndQuantity(product, newQuantity);
            cartItem.setQuantity(newQuantity);
        } else {
            cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setProduct(product);
            cartItem.setQuantity(cartRequest.getQuantity());
            cartItem.setPriceAtAddition(product.getPrice());
            cart.getCartItems().add(cartItem);
        }

        cartItemRepository.save(cartItem);
        return buildCartResponse(cart);
    }

    public CartResponse updateCartItem(Long cartItemId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }

        Cart cart = getOrCreateCart();
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart item with id " + cartItemId + " not found!"));

        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new ResourceNotFoundException(
                    "Cart item with id " + cartItemId + " not found!");
        }

        validateProductAndQuantity(cartItem.getProduct(), quantity);
        cartItem.setQuantity(quantity);
        cartItemRepository.save(cartItem);

        return buildCartResponse(cart);
    }

    public CartResponse removeFromCart(Long cartItemId) {
        Cart cart = getOrCreateCart();
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart item with id " + cartItemId + " not found!"));

        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new ResourceNotFoundException(
                    "Cart item with id " + cartItemId + " not found!");
        }

        cart.getCartItems().remove(cartItem);
        cartItemRepository.delete(cartItem);
        return buildCartResponse(cart);
    }

    public void clearCart() {
        Cart cart = getOrCreateCart();
        cartItemRepository.deleteByCartId(cart.getId());
        cart.getCartItems().clear();
    }

    public CartResponse getCartSummary() {
        return buildCartResponse(getOrCreateCart());
    }

    private Cart getOrCreateCart() {
        User user = getAuthenticatedUser();
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUser(user);
                    return cartRepository.save(cart);
                });
    }

    private User getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserDetails principal)) {
            throw new IllegalArgumentException("User is not authenticated");
        }

        return userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Authenticated user not found"));
    }

    private void validateProductAndQuantity(Product product, int quantity) {
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new IllegalArgumentException("Product is not active");
        }
        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException(
                    "Requested quantity exceeds available stock");
        }
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());

        CartResponse response = new CartResponse();
        response.setId(cart.getId());
        response.setUserId(cart.getUser().getId());
        response.setCreatedAt(cart.getCreatedAt());
        response.setUpdatedAt(cart.getUpdatedAt());

        BigDecimal totalAmount = BigDecimal.ZERO;
        int itemCount = 0;

        for (CartItem cartItem : cartItems) {
            CartItemResponse itemResponse = new CartItemResponse();
            itemResponse.setCartItemId(cartItem.getId());
            itemResponse.setProductId(cartItem.getProduct().getId());
            itemResponse.setProductName(cartItem.getProduct().getName());
            itemResponse.setProductImage(cartItem.getProduct().getImageUrl());
            itemResponse.setQuantity(cartItem.getQuantity());
            itemResponse.setPriceAtAddition(cartItem.getPriceAtAddition());

            BigDecimal subTotal = cartItem.getPriceAtAddition()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            itemResponse.setSubTotal(subTotal);

            response.getItems().add(itemResponse);
            totalAmount = totalAmount.add(subTotal);
            itemCount += cartItem.getQuantity();
        }

        response.setItemCount(itemCount);
        response.setTotalAmount(totalAmount);
        return response;
    }
}
