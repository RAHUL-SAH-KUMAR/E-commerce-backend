package com.ecommerce.controller;

import com.ecommerce.dto.WishlistItemResponse;
import com.ecommerce.service.WishlistService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@Tag(name = "Wishlist", description = "Authenticated customer wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public ResponseEntity<List<WishlistItemResponse>> getAll(Authentication authentication) {
        return ResponseEntity.ok(wishlistService.getForUser(authentication.getName()));
    }

    @PostMapping("/{productId}")
    public ResponseEntity<WishlistItemResponse> add(Authentication authentication, @PathVariable Long productId) {
        WishlistItemResponse response = wishlistService.add(authentication.getName(), productId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> remove(Authentication authentication, @PathVariable Long productId) {
        wishlistService.remove(authentication.getName(), productId);
        return ResponseEntity.noContent().build();
    }
}
