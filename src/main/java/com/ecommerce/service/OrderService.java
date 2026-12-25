package com.ecommerce.service;

import com.ecommerce.dto.request.PlaceOrderRequest;
import com.ecommerce.dto.response.AddressResponse;
import com.ecommerce.dto.response.OrderItemResponse;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.entity.*;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        CartItemRepository cartItemRepository,
                        AddressRepository addressRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public OrderResponse placeOrder(PlaceOrderRequest request) {
        User user = getAuthenticatedUser();

        Address address = addressRepository.findByIdAndUserId(
                        request.getAddressId(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address with id " + request.getAddressId() + " not found!"));

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Cart is empty"));

        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Cart is empty");
        }

        Order order = new Order();
        order.setUser(user);
        order.setAddress(address);
        copyAddressSnapshot(order, address);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : cartItems) {
            Product product = productRepository.findByIdForUpdate(cartItem.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with id " + cartItem.getProduct().getId() + " not found!"));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new IllegalStateException(
                        "Product " + product.getName() + " is not active");
            }
            if (cartItem.getQuantity() > product.getStockQuantity()) {
                throw new IllegalStateException(
                        "Insufficient stock for product " + product.getName());
            }

            product.setStockQuantity(
                    product.getStockQuantity() - cartItem.getQuantity());

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(product.getImageUrl());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(product.getPrice());

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            orderItem.setSubtotal(subtotal);
            order.getOrderItems().add(orderItem);
            totalAmount = totalAmount.add(subtotal);
        }

        order.setTotalAmount(totalAmount);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(totalAmount);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setMockPayment(true);
        order.setPayment(payment);

        Order savedOrder = orderRepository.save(order);
        cartItemRepository.deleteByCartId(cart.getId());
        cart.getCartItems().clear();

        return buildOrderResponse(savedOrder);
    }

    public List<OrderResponse> getMyOrders() {
        User user = getAuthenticatedUser();
        List<Order> orders =
                orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        return orders.stream()
                .map(order -> {
                    ensureAddressSnapshot(order);
                    return buildOrderResponse(order);
                })
                .toList();
    }

    public OrderResponse getMyOrderById(Long orderId) {
        User user = getAuthenticatedUser();
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order with id " + orderId + " not found!"));
        ensureAddressSnapshot(order);
        return buildOrderResponse(order);
    }

    public OrderResponse cancelOrder(Long orderId) {
        User user = getAuthenticatedUser();
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order with id " + orderId + " not found!"));

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Order cannot be cancelled in status " + order.getStatus());
        }

        if (order.getPayment() != null
                && order.getPayment().getStatus() == PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Paid orders cannot be cancelled directly");
        }

        for (OrderItem orderItem : order.getOrderItems()) {
            Product product = productRepository.findByIdForUpdate(
                            orderItem.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with id " + orderItem.getProduct().getId()
                                    + " not found!"));
            product.setStockQuantity(
                    product.getStockQuantity() + orderItem.getQuantity());
        }

        order.setStatus(OrderStatus.CANCELLED);
        if (order.getPayment() != null) {
            order.getPayment().setStatus(PaymentStatus.FAILED);
        }

        return buildOrderResponse(orderRepository.save(order));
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

    private OrderResponse buildOrderResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setUserId(order.getUser().getId());
        ensureAddressSnapshot(order);
        response.setAddress(buildAddressSnapshot(order));
        response.setStatus(order.getStatus());
        response.setTotalAmount(order.getTotalAmount());
        response.setCreatedAt(order.getCreatedAt());
        response.setUpdatedAt(order.getUpdatedAt());

        for (OrderItem orderItem : order.getOrderItems()) {
            OrderItemResponse itemResponse = new OrderItemResponse();
            itemResponse.setId(orderItem.getId());
            itemResponse.setProductId(orderItem.getProduct().getId());
            itemResponse.setProductName(orderItem.getProductName());
            itemResponse.setProductImage(orderItem.getProductImage());
            itemResponse.setQuantity(orderItem.getQuantity());
            itemResponse.setUnitPrice(orderItem.getUnitPrice());
            itemResponse.setSubtotal(orderItem.getSubtotal());
            response.getOrderItems().add(itemResponse);
        }

        if (order.getPayment() != null) {
            Payment payment = order.getPayment();
            PaymentResponse paymentResponse = new PaymentResponse();
            paymentResponse.setId(payment.getId());
            paymentResponse.setOrderId(order.getId());
            paymentResponse.setAmount(payment.getAmount());
            paymentResponse.setPaymentMethod(payment.getPaymentMethod());
            paymentResponse.setStatus(payment.getStatus());
            paymentResponse.setTransactionReference(
                    payment.getTransactionReference());
            paymentResponse.setMockPayment(payment.getMockPayment());
            paymentResponse.setCreatedAt(payment.getCreatedAt());
            paymentResponse.setUpdatedAt(payment.getUpdatedAt());
            response.setPayment(paymentResponse);
        }

        return response;
    }

    private void ensureAddressSnapshot(Order order) {
        if (order.getDeliveryFullName() == null
                && order.getAddress() != null) {
            copyAddressSnapshot(order, order.getAddress());
            orderRepository.save(order);
        }
    }

    private void copyAddressSnapshot(Order order, Address address) {
        order.setDeliveryFullName(address.getFullName());
        order.setDeliveryPhone(address.getPhone());
        order.setDeliveryAddressLine1(address.getAddressLine1());
        order.setDeliveryAddressLine2(address.getAddressLine2());
        order.setDeliveryCity(address.getCity());
        order.setDeliveryState(address.getState());
        order.setDeliveryCountry(address.getCountry());
        order.setDeliveryPostalCode(address.getPostalCode());
    }

    private AddressResponse buildAddressSnapshot(Order order) {
        AddressResponse response = new AddressResponse();
        if (order.getAddress() != null) {
            response.setId(order.getAddress().getId());
        }
        response.setFullName(order.getDeliveryFullName());
        response.setPhone(order.getDeliveryPhone());
        response.setAddressLine1(order.getDeliveryAddressLine1());
        response.setAddressLine2(order.getDeliveryAddressLine2());
        response.setCity(order.getDeliveryCity());
        response.setState(order.getDeliveryState());
        response.setCountry(order.getDeliveryCountry());
        response.setPostalCode(order.getDeliveryPostalCode());
        return response;
    }
}
