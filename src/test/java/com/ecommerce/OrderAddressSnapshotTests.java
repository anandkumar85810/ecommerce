package com.ecommerce;

import com.ecommerce.dto.request.PlaceOrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.Address;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.CartItem;
import com.ecommerce.entity.Category;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.repository.AddressRepository;
import com.ecommerce.repository.CartItemRepository;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.OrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderAddressSnapshotTests {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void placeOrderCopiesSelectedAddressIntoOrderSnapshot() {
        User user = authenticatedUser();
        Address address = address();
        Cart cart = new Cart();
        cart.setId(2L);
        cart.setUser(user);

        Product product = new Product();
        product.setId(3L);
        product.setName("Phone");
        product.setPrice(BigDecimal.valueOf(100));
        product.setStockQuantity(5);
        product.setActive(true);
        product.setCategory(new Category());

        CartItem cartItem = new CartItem();
        cartItem.setId(4L);
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cartItem.setPriceAtAddition(BigDecimal.valueOf(100));

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(addressRepository.findByIdAndUserId(7L, 1L))
                .thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(1L))
                .thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(2L))
                .thenReturn(List.of(cartItem));
        when(productRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(product));
        when(orderRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderService service = new OrderService(
                orderRepository,
                cartRepository,
                cartItemRepository,
                addressRepository,
                productRepository,
                userRepository);

        PlaceOrderRequest request = new PlaceOrderRequest();
        request.setAddressId(7L);
        request.setPaymentMethod(
                com.ecommerce.entity.PaymentMethod.UPI);

        OrderResponse response = service.placeOrder(request);

        assertEquals("Original Customer", response.getAddress().getFullName());
        assertEquals("1111111111", response.getAddress().getPhone());
        assertEquals("10 Original Road", response.getAddress().getAddressLine1());
        assertEquals("Pune", response.getAddress().getCity());
        assertEquals("Maharashtra", response.getAddress().getState());
        assertEquals("411001", response.getAddress().getPostalCode());
        assertEquals("India", response.getAddress().getCountry());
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

    private Address address() {
        Address address = new Address();
        address.setId(7L);
        address.setFullName("Original Customer");
        address.setPhone("1111111111");
        address.setAddressLine1("10 Original Road");
        address.setAddressLine2("Old Area");
        address.setCity("Pune");
        address.setState("Maharashtra");
        address.setPostalCode("411001");
        address.setCountry("India");
        return address;
    }
}
