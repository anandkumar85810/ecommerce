package com.ecommerce;

import com.ecommerce.dto.request.PaymentRequest;
import com.ecommerce.entity.MockPaymentResult;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.OrderStatus;
import com.ecommerce.entity.Payment;
import com.ecommerce.entity.PaymentMethod;
import com.ecommerce.entity.PaymentStatus;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.PaymentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentStateSynchronizationTests {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void successfulMockPaymentConfirmsOrder() {
        User user = authenticatedUser();
        Order order = order(PaymentStatus.PENDING, OrderStatus.PENDING);
        Payment payment = payment(order, PaymentStatus.PENDING);

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderIdAndOrderUserIdForUpdate(10L, 1L))
                .thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(orderRepository.save(order)).thenReturn(order);

        PaymentRequest request = paymentRequest(
                MockPaymentResult.SUCCESS);
        PaymentService service = service();

        service.processMockPayment(request);

        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(orderRepository).save(order);
        verify(paymentRepository).save(payment);
    }

    @Test
    void failedMockPaymentLeavesOrderPending() {
        User user = authenticatedUser();
        Order order = order(PaymentStatus.PENDING, OrderStatus.PENDING);
        Payment payment = payment(order, PaymentStatus.PENDING);

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderIdAndOrderUserIdForUpdate(10L, 1L))
                .thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(orderRepository.save(order)).thenReturn(order);

        PaymentRequest request = paymentRequest(
                MockPaymentResult.FAILED);

        service().processMockPayment(request);

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(orderRepository).save(order);
        verify(paymentRepository).save(payment);
    }

    @Test
    void duplicateSuccessfulPaymentIsRejected() {
        User user = authenticatedUser();
        Order order = order(PaymentStatus.SUCCESS, OrderStatus.CONFIRMED);
        Payment payment = payment(order, PaymentStatus.SUCCESS);

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderIdAndOrderUserIdForUpdate(10L, 1L))
                .thenReturn(Optional.of(payment));

        PaymentRequest request = paymentRequest(
                MockPaymentResult.SUCCESS);

        assertThrows(IllegalStateException.class,
                () -> service().processMockPayment(request));

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void otherUsersOrderPaymentIsNotAccessible() {
        User user = authenticatedUser();

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderIdAndOrderUserIdForUpdate(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service().processMockPayment(
                        paymentRequest(MockPaymentResult.SUCCESS)));

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void cancelledOrderCannotBePaid() {
        User user = authenticatedUser();
        Order order = order(PaymentStatus.PENDING, OrderStatus.CANCELLED);
        Payment payment = payment(order, PaymentStatus.PENDING);

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderIdAndOrderUserIdForUpdate(10L, 1L))
                .thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class,
                () -> service().processMockPayment(
                        paymentRequest(MockPaymentResult.SUCCESS)));

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    private PaymentService service() {
        return new PaymentService(
                paymentRepository,
                orderRepository,
                userRepository);
    }

    private User authenticatedUser() {
        User user = new User();
        user.setId(1L);
        user.setEmail("customer@example.com");

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("customer@example.com")
                .password("password")
                .roles("CUSTOMER")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities()));

        return user;
    }

    private Order order(PaymentStatus paymentStatus,
                        OrderStatus orderStatus) {
        Order order = new Order();
        order.setId(10L);
        order.setStatus(orderStatus);
        return order;
    }

    private Payment payment(Order order, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setId(20L);
        payment.setOrder(order);
        payment.setAmount(java.math.BigDecimal.valueOf(100));
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setStatus(status);
        payment.setMockPayment(true);
        order.setPayment(payment);
        return payment;
    }

    private com.ecommerce.dto.request.PaymentRequest paymentRequest(
            MockPaymentResult mockResult) {
        com.ecommerce.dto.request.PaymentRequest request =
                new com.ecommerce.dto.request.PaymentRequest();
        request.setOrderId(10L);
        request.setPaymentMethod(PaymentMethod.UPI);
        request.setMockResult(mockResult);
        return request;
    }
}
