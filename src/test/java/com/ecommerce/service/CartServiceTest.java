package com.ecommerce.service;

import com.ecommerce.dto.CartItemRequest;
import com.ecommerce.dto.CartResponse;
import com.ecommerce.entity.*;
import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.repository.CartItemRepository;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Product product;
    private Cart cart;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@test.com").build();
        product = Product.builder().id(1L).name("Headphones")
                .price(BigDecimal.valueOf(2999)).stock(5)
                .category(Category.builder().id(1L).name("Electronics").build()).build();
        cart = Cart.builder().id(1L).user(user).build();
    }

    @Test
    void addItem_throwsInsufficientStock_whenRequestedQuantityExceedsStock() {
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        CartItemRequest request = new CartItemRequest();
        request.setProductId(1L);
        request.setQuantity(10); // stock is only 5

        assertThatThrownBy(() -> cartService.addItem("customer@test.com", request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Headphones");
    }

    @Test
    void addItem_addsNewLineItem_whenProductNotAlreadyInCart() {
        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.empty());

        CartItemRequest request = new CartItemRequest();
        request.setProductId(1L);
        request.setQuantity(2);

        CartResponse response = cartService.addItem("customer@test.com", request);

        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(5998));
    }

    @Test
    void addItem_mergesQuantity_whenProductAlreadyInCart() {
        CartItem existing = CartItem.builder().id(10L).cart(cart).product(product).quantity(1).build();
        cart.addItem(existing);

        when(userRepository.findByEmail("customer@test.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.of(existing));

        CartItemRequest request = new CartItemRequest();
        request.setProductId(1L);
        request.setQuantity(2);

        CartResponse response = cartService.addItem("customer@test.com", request);

        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getQuantity()).isEqualTo(3); // 1 existing + 2 new
    }
}
