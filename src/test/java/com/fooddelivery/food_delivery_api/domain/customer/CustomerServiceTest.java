package com.fooddelivery.food_delivery_api.domain.customer;

import com.fooddelivery.food_delivery_api.domain.address.Address;
import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressService;
import com.fooddelivery.food_delivery_api.domain.address.RecordAddress;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.user.User;
import com.fooddelivery.food_delivery_api.domain.user.UserRepository;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void createsCustomerWithLinkedUserAndEncodedPassword() {
        var addressData = new RecordAddress("10 Main St", "Springfield", "IL", 62701, "US", "Home");
        var request = new CreateCustomerRequest(
                "Alex", "Smith", "alex@example.com", "555-0100", addressData, "secret-password"
        );
        when(userRepository.existsByEmail("alex@example.com")).thenReturn(false);
        when(addressService.resolveMapboxId(addressData)).thenReturn("mapbox-address-id");
        when(passwordEncoder.encode("secret-password")).thenReturn("$2a$encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(12L);
            return user;
        });
        doAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setId(5L);
            return customer;
        }).when(customerRepository).save(any(Customer.class));
        when(addressService.create(
                AddressEntityType.CUSTOMER, 5L, "mapbox-address-id", "Home"
        )).thenReturn(new Address(
                20L, AddressEntityType.CUSTOMER, 5L, "mapbox-address-id", "Home", true
        ));

        var response = customerService.createCustomer(request);

        var savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals("alex@example.com", savedUser.getValue().getEmail());
        assertEquals("555-0100", savedUser.getValue().getPhoneNumber());
        assertEquals("$2a$encoded-password", savedUser.getValue().getPasswordHash());
        assertEquals("alex@example.com", response.email());
        assertEquals("555-0100", response.phone());
        assertEquals(20L, response.addressId());
        verify(passwordEncoder).encode("secret-password");

        var savedCustomer = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository, org.mockito.Mockito.times(2)).save(savedCustomer.capture());
        assertEquals(12L, savedCustomer.getAllValues().get(0).getUser().getId());
    }

    @Test
    void rejectsDuplicateAccountEmailBeforeCreatingCustomer() {
        var request = new CreateCustomerRequest(
                "Alex", "Smith", "alex@example.com", "555-0100",
                new RecordAddress("10 Main St", "Springfield", "IL", 62701, "US", "Home"),
                "secret-password"
        );
        when(userRepository.existsByEmail("alex@example.com")).thenReturn(true);

        assertThrows(ValidationException.class, () -> customerService.createCustomer(request));

        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
    }
}
