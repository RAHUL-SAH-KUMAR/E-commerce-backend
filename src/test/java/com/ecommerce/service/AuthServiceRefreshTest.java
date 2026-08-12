package com.ecommerce.service;

import com.ecommerce.entity.RefreshToken;
import com.ecommerce.entity.Role;
import com.ecommerce.entity.User;
import com.ecommerce.repository.RefreshTokenRepository;
import com.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceRefreshTest {

    @Mock private UserRepository userRepository;
    @Mock private com.ecommerce.repository.CartRepository cartRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock private org.springframework.security.authentication.AuthenticationManager authenticationManager;
    @Mock private com.ecommerce.security.JwtUtil jwtUtil;
    @Mock private UserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("customer@test.com").role(Role.CUSTOMER).build();
    }

    @Test
    void refresh_throwsBadCredentials_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("bogus")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("bogus"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_throwsBadCredentials_whenTokenRevoked() {
        RefreshToken revoked = RefreshToken.builder()
                .id(1L).user(user).token("revoked-token")
                .expiryDate(LocalDateTime.now().plusDays(1))
                .revoked(true)
                .build();
        when(refreshTokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authService.refresh("revoked-token"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_throwsBadCredentials_whenTokenExpired() {
        RefreshToken expired = RefreshToken.builder()
                .id(1L).user(user).token("expired-token")
                .expiryDate(LocalDateTime.now().minusDays(1))
                .revoked(false)
                .build();
        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.refresh("expired-token"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_rotatesToken_whenValid() {
        RefreshToken valid = RefreshToken.builder()
                .id(1L).user(user).token("valid-token")
                .expiryDate(LocalDateTime.now().plusDays(1))
                .revoked(false)
                .build();
        when(refreshTokenRepository.findByToken("valid-token")).thenReturn(Optional.of(valid));

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("customer@test.com").password("x")
                .authorities(List.of()).build();
        when(userDetailsService.loadUserByUsername("customer@test.com")).thenReturn(userDetails);
        when(jwtUtil.generateToken(any(), any())).thenReturn("new-access-token");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("new-refresh-token");
        when(jwtUtil.getRefreshTokenExpirationMs()).thenReturn(604800000L);

        authService.refresh("valid-token");

        // Old token must be revoked so it can't be replayed
        verify(refreshTokenRepository, atLeastOnce()).save(argThat(rt -> rt.getToken().equals("valid-token") && rt.isRevoked()));
        // A brand new refresh token row must be persisted
        verify(refreshTokenRepository).save(argThat(rt -> rt.getToken().equals("new-refresh-token")));
    }
}
