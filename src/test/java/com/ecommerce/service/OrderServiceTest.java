package com.ecommerce.service;

import com.ecommerce.dto.CheckoutRequest;
import com.ecommerce.dto.OrderResponse;
import com.ecommerce.entity.*;
import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the checkout flow - the highest-risk business logic in the app
 * (stock decrement, total calculation, cart clearing all have to happen atomically).
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private CartService cartService;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private CouponService couponService;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Address address;
    private Product product;
    private Cart cart;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@test.com").role(Role.CUSTOMER).build();
        address = Address.builder().id(1L).user(user).line1("123 Main St").city("Bengaluru")
                .state("KA").zipCode("560001").country("IN").build();
        product = Product.builder().id(1L).name("Wireless Mouse")
                .price(BigDecimal.valueOf(799)).stock(10).category(
                        Category.builder().id(1L).name("Electronics").build()).build();

        cart = Cart.builder().id(1L).user(user).build();
        CartItem item = CartItem.builder().id(1L).cart(cart).product(product).quantity(2).build();
        cart.addItem(item);
    }

    @Test
    void checkout_succeedsAndDecrementsStock() {
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartService.getOrCreateCart("customer@test.com")).thenReturn(cart);
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(100L);
            return o;
        });

        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(1L);

        OrderResponse response = orderService.checkout("customer@test.com", request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(1598));
        assertThat(response.getStatus()).isEqualTo("PENDING");
        assertThat(product.getStock()).isEqualTo(8); // 10 - 2

        verify(productRepository).save(product);
        verify(cartItemRepository).deleteAll(anyList());
    }

    @Test
    void checkout_throwsWhenStockInsufficient() {
        product.setStock(1); // less than requested quantity of 2

        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartService.getOrCreateCart("customer@test.com")).thenReturn(cart);
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));

        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(1L);

        assertThatThrownBy(() -> orderService.checkout("customer@test.com", request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Wireless Mouse");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void checkout_throwsWhenCartIsEmpty() {
        Cart emptyCart = Cart.builder().id(2L).user(user).build();

        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartService.getOrCreateCart("customer@test.com")).thenReturn(emptyCart);

        CheckoutRequest request = new CheckoutRequest();
        request.setAddressId(1L);

        assertThatThrownBy(() -> orderService.checkout("customer@test.com", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("empty cart");
    }
}
