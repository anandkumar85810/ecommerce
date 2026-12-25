package com.ecommerce.service;

import com.ecommerce.dto.request.PaymentRequest;
import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.entity.*;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.PaymentRepository;
import com.ecommerce.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          UserRepository userRepository) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    public PaymentResponse processMockPayment(PaymentRequest request) {
        User user = getAuthenticatedUser();
        Payment payment = paymentRepository.findByOrderIdAndOrderUserId(
                        request.getOrderId(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment for order " + request.getOrderId()
                                + " not found!"));

        if (!payment.getPaymentMethod().equals(request.getPaymentMethod())) {
            throw new IllegalArgumentException(
                    "Payment method does not match the order payment");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.REFUND_REQUESTED
                || payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new IllegalStateException(
                    "Payment cannot be processed again");
        }

        if (request.getMockResult() == MockPaymentResult.SUCCESS) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionReference(
                    "MOCK-" + UUID.randomUUID());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setTransactionReference(null);
        }

        return buildPaymentResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        User user = getAuthenticatedUser();
        Payment payment = paymentRepository.findByOrderIdAndOrderUserId(
                        orderId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment for order " + orderId + " not found!"));
        return buildPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getMyPayments() {
        User user = getAuthenticatedUser();
        return paymentRepository.findByOrderUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::buildPaymentResponse)
                .toList();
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

    private PaymentResponse buildPaymentResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.setId(payment.getId());
        response.setOrderId(payment.getOrder().getId());
        response.setAmount(payment.getAmount());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setStatus(payment.getStatus());
        response.setTransactionReference(payment.getTransactionReference());
        response.setMockPayment(payment.getMockPayment());
        response.setCreatedAt(payment.getCreatedAt());
        response.setUpdatedAt(payment.getUpdatedAt());
        return response;
    }
}
