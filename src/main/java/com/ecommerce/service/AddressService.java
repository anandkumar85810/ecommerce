package com.ecommerce.service;

import com.ecommerce.dto.request.AddressRequest;
import com.ecommerce.dto.response.AddressResponse;
import com.ecommerce.entity.Address;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.AddressRepository;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AddressService {

    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository,
                          OrderRepository orderRepository,
                          UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public List<AddressResponse> getMyAddresses() {
        User user = getAuthenticatedUser();
        return addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(user.getId())
                .stream()
                .map(this::buildAddressResponse)
                .toList();
    }

    public AddressResponse getMyAddressById(Long addressId) {
        User user = getAuthenticatedUser();
        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address with id " + addressId + " not found!"));
        return buildAddressResponse(address);
    }

    public AddressResponse createAddress(AddressRequest request) {
        User user = getAuthenticatedUser();

        boolean hasAddresses = !addressRepository
                .findByUserIdOrderByIsDefaultDescCreatedAtDesc(user.getId())
                .isEmpty();

        Address address = new Address();
        applyAddressRequest(address, request);
        address.setUser(user);
        address.setIsDefault(!hasAddresses || Boolean.TRUE.equals(request.getIsDefault()));

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            clearDefaultAddresses(user.getId());
        }

        return buildAddressResponse(addressRepository.save(address));
    }

    public AddressResponse updateAddress(Long addressId, AddressRequest request) {
        User user = getAuthenticatedUser();
        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address with id " + addressId + " not found!"));

        applyAddressRequest(address, request);

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            clearDefaultAddresses(user.getId());
            address.setIsDefault(true);
        } else if (Boolean.TRUE.equals(address.getIsDefault())) {
            address.setIsDefault(true);
        } else {
            address.setIsDefault(false);
        }

        return buildAddressResponse(addressRepository.save(address));
    }

    public void deleteAddress(Long addressId) {
        User user = getAuthenticatedUser();
        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address with id " + addressId + " not found!"));

        boolean wasDefault = Boolean.TRUE.equals(address.getIsDefault());

        for (Order order : orderRepository.findByAddressId(addressId)) {
            if (order.getDeliveryFullName() == null) {
                order.setDeliveryFullName(address.getFullName());
                order.setDeliveryPhone(address.getPhone());
                order.setDeliveryAddressLine1(address.getAddressLine1());
                order.setDeliveryAddressLine2(address.getAddressLine2());
                order.setDeliveryCity(address.getCity());
                order.setDeliveryState(address.getState());
                order.setDeliveryCountry(address.getCountry());
                order.setDeliveryPostalCode(address.getPostalCode());
            }
            order.setAddress(null);
            orderRepository.save(order);
        }

        addressRepository.delete(address);

        if (wasDefault) {
            addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(user.getId())
                    .stream()
                    .findFirst()
                    .ifPresent(nextDefault -> {
                        nextDefault.setIsDefault(true);
                        addressRepository.save(nextDefault);
                    });
        }
    }

    public AddressResponse setDefaultAddress(Long addressId) {
        User user = getAuthenticatedUser();
        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address with id " + addressId + " not found!"));

        clearDefaultAddresses(user.getId());
        address.setIsDefault(true);
        return buildAddressResponse(addressRepository.save(address));
    }

    private void clearDefaultAddresses(Long userId) {
        addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId)
                .forEach(address -> {
                    if (Boolean.TRUE.equals(address.getIsDefault())) {
                        address.setIsDefault(false);
                        addressRepository.save(address);
                    }
                });
    }

    private void applyAddressRequest(Address address, AddressRequest request) {
        address.setFullName(request.getFullName());
        address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setCountry(request.getCountry());
        address.setPostalCode(request.getPostalCode());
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

    private AddressResponse buildAddressResponse(Address address) {
        AddressResponse response = new AddressResponse();
        response.setId(address.getId());
        response.setFullName(address.getFullName());
        response.setPhone(address.getPhone());
        response.setAddressLine1(address.getAddressLine1());
        response.setAddressLine2(address.getAddressLine2());
        response.setCity(address.getCity());
        response.setState(address.getState());
        response.setCountry(address.getCountry());
        response.setPostalCode(address.getPostalCode());
        response.setIsDefault(address.getIsDefault());
        response.setCreatedAt(address.getCreatedAt());
        response.setUpdatedAt(address.getUpdatedAt());
        return response;
    }
}
