package com.riderent.service;

import com.riderent.model.Customer;
import com.riderent.model.UserRole;
import com.riderent.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void createCustomerAlwaysUsesUserRole() {
        Customer customer = customer("new@example.com", "DL200");
        customer.setRole(UserRole.ADMIN);

        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer savedCustomer = customerService.createCustomer(customer);

        assertEquals(UserRole.USER, savedCustomer.getRole());
    }

    @Test
    void updateCustomerRejectsDuplicateLicenseNumber() {
        Customer existingCustomer = customer("existing@example.com", "DL201");
        existingCustomer.setId(1L);
        Customer otherCustomer = customer("other@example.com", "DL999");
        otherCustomer.setId(2L);
        Customer update = customer("existing@example.com", "DL999");

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existingCustomer));
        when(customerRepository.findByLicenseNumber("DL999")).thenReturn(Optional.of(otherCustomer));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> customerService.updateCustomer(1L, update));

        assertEquals("Customer with license number DL999 already exists", exception.getMessage());
        verify(customerRepository, never()).save(any());
    }

    private static Customer customer(String email, String licenseNumber) {
        return new Customer("Test", "User", email, "555-0100", licenseNumber);
    }
}
