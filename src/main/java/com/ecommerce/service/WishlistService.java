package com.ecommerce.service;

import com.ecommerce.dto.WishlistItemResponse;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.entity.WishlistItem;
import com.ecommerce.exception.DuplicateResourceException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.repository.WishlistItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional
    public WishlistItemResponse add(String userEmail, Long productId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        if (wishlistItemRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            throw new DuplicateResourceException("Product is already in your wishlist");
        }

        WishlistItem item = WishlistItem.builder().user(user).product(product).build();
        return toResponse(wishlistItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> getForUser(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return wishlistItemRepository.findByUserId(user.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional
    public void remove(String userEmail, Long productId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        wishlistItemRepository.deleteByUserIdAndProductId(user.getId(), productId);
    }

    private WishlistItemResponse toResponse(WishlistItem item) {
        return WishlistItemResponse.builder()
                .id(item.getId())
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .price(item.getProduct().getPrice())
                .imageUrl(item.getProduct().getImageUrl())
                .inStock(item.getProduct().getStock() > 0)
                .build();
    }
}
