package com.ecommerce.service;

import com.ecommerce.dto.request.CartItemRequest;
import com.ecommerce.dto.response.CartItemResponse;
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

@Service
@Transactional
public class CartItemService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartItemService(CartRepository cartRepository,
                           CartItemRepository cartItemRepository,
                           ProductRepository productRepository,
                           UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public List<CartItemResponse> getCartItems() {
        Cart cart = getOrCreateCart();
        return cartItemRepository.findByCartId(cart.getId())
                .stream()
                .map(this::buildCartItemResponse)
                .toList();
    }

    public CartItemResponse getCartItemById(Long cartItemId) {
        Cart cart = getOrCreateCart();
        CartItem cartItem = findOwnedCartItem(cart, cartItemId);
        return buildCartItemResponse(cartItem);
    }

    public CartItemResponse addCartItem(CartItemRequest request) {
        Cart cart = getOrCreateCart();
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product with id " + request.getProductId() + " not found!"));

        validateProductAndQuantity(product, request.getQuantity());

        CartItem cartItem = cartItemRepository
                .findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> {
                    CartItem newItem = new CartItem();
                    newItem.setCart(cart);
                    newItem.setProduct(product);
                    newItem.setQuantity(0);
                    newItem.setPriceAtAddition(product.getPrice());
                    return newItem;
                });

        int newQuantity = cartItem.getQuantity() + request.getQuantity();
        validateProductAndQuantity(product, newQuantity);
        cartItem.setQuantity(newQuantity);

        return buildCartItemResponse(cartItemRepository.save(cartItem));
    }

    public CartItemResponse updateCartItem(Long cartItemId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }

        Cart cart = getOrCreateCart();
        CartItem cartItem = findOwnedCartItem(cart, cartItemId);
        validateProductAndQuantity(cartItem.getProduct(), quantity);
        cartItem.setQuantity(quantity);

        return buildCartItemResponse(cartItemRepository.save(cartItem));
    }

    public void removeCartItem(Long cartItemId) {
        Cart cart = getOrCreateCart();
        CartItem cartItem = findOwnedCartItem(cart, cartItemId);
        cartItemRepository.delete(cartItem);
    }

    public void clearCartItems() {
        Cart cart = getOrCreateCart();
        cartItemRepository.deleteByCartId(cart.getId());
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

    private CartItem findOwnedCartItem(Cart cart, Long cartItemId) {
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cart item with id " + cartItemId + " not found!"));

        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new ResourceNotFoundException(
                    "Cart item with id " + cartItemId + " not found!");
        }

        return cartItem;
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

    private CartItemResponse buildCartItemResponse(CartItem cartItem) {
        CartItemResponse response = new CartItemResponse();
        response.setCartItemId(cartItem.getId());
        response.setProductId(cartItem.getProduct().getId());
        response.setProductName(cartItem.getProduct().getName());
        response.setProductImage(cartItem.getProduct().getImageUrl());
        response.setQuantity(cartItem.getQuantity());
        response.setPriceAtAddition(cartItem.getPriceAtAddition());
        response.setSubTotal(cartItem.getPriceAtAddition()
                .multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        return response;
    }
}
