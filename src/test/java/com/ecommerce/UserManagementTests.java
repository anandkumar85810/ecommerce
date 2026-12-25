package com.ecommerce;

import com.ecommerce.dto.request.UserRequest;
import com.ecommerce.dto.request.UserUpdateRequest;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.entity.Role;
import com.ecommerce.entity.User;
import com.ecommerce.exception.DuplicateResourceException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createRejectsDuplicateEmail() {
        UserRequest request = createRequest();
        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(true);

        UserService service = new UserService(
                userRepository, passwordEncoder);

        assertThrows(DuplicateResourceException.class,
                () -> service.createUser(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void createHashesPasswordAndNeverReturnsIt() {
        UserRequest request = createRequest();
        User user = user();

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("plainPassword"))
                .thenReturn("$2a$encodedPassword");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        UserResponse response = new UserService(
                userRepository, passwordEncoder).createUser(request);

        assertEquals(1L, response.getId());
        verify(passwordEncoder).encode("plainPassword");
    }

    @Test
    void getUserByIdReturnsId() {
        User user = user();
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        UserResponse response = new UserService(
                userRepository, passwordEncoder).getUserById(1L);

        assertEquals(1L, response.getId());
        assertEquals("customer@example.com", response.getEmail());
    }

    @Test
    void updateAllowsCurrentEmailAndHashesPassword() {
        User user = user();
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPassword"))
                .thenReturn("$2a$encodedPassword");
        when(userRepository.save(user)).thenReturn(user);

        UserUpdateRequest request = updateRequest();
        request.setPassword("newPassword");

        UserResponse response = new UserService(
                userRepository, passwordEncoder).updateUser(1L, request);

        assertEquals(1L, response.getId());
        assertEquals("$2a$encodedPassword", user.getPassword());
        verify(passwordEncoder).encode("newPassword");
    }

    @Test
    void updateRejectsEmailOwnedByAnotherUser() {
        User user = user();
        User other = user();
        other.setId(2L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail("used@example.com"))
                .thenReturn(Optional.of(other));

        UserUpdateRequest request = updateRequest();
        request.setEmail("used@example.com");

        assertThrows(DuplicateResourceException.class,
                () -> new UserService(
                        userRepository, passwordEncoder)
                        .updateUser(1L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateWithoutPasswordKeepsExistingHash() {
        User user = user();
        user.setPassword("$2a$existingHash");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserUpdateRequest request = updateRequest();
        request.setPassword(null);

        new UserService(
                userRepository, passwordEncoder).updateUser(1L, request);

        assertEquals("$2a$existingHash", user.getPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void updateMissingUserReturnsNotFound() {
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> new UserService(
                        userRepository, passwordEncoder)
                        .updateUser(99L, updateRequest()));
    }

    private UserRequest createRequest() {
        UserRequest request = new UserRequest();
        request.setFullName("Customer");
        request.setEmail("customer@example.com");
        request.setPassword("plainPassword");
        request.setPhone("9999999999");
        return request;
    }

    private UserUpdateRequest updateRequest() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setFullName("Customer");
        request.setEmail("customer@example.com");
        request.setPhone("9999999999");
        return request;
    }

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Customer");
        user.setEmail("customer@example.com");
        user.setPassword("$2a$existingHash");
        user.setPhone("9999999999");
        user.setRole(Role.CUSTOMER);
        user.setActive(true);
        return user;
    }
}
