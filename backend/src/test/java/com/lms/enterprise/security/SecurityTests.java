package com.lms.enterprise.security;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityTests {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    private final JwtService jwtService = new JwtService(
            "EnterpriseLmsSuperSecretJwtKeyForSigningTokensAtLeast256BitsLong2026!", 3600000L, 604800000L);

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void jwtServiceGeneratesAndValidatesAccessAndRefreshTokens() {
        User user = TestFixtures.user(1L, "alice", Role.TRAINER);
        CustomUserDetails details = TestFixtures.details(user);

        String access = jwtService.generateAccessToken(details);
        String refresh = jwtService.generateRefreshToken(details);

        assertThat(jwtService.isValidAccessToken(access)).isTrue();
        assertThat(jwtService.isValidRefreshToken(access)).isFalse();
        assertThat(jwtService.isValidRefreshToken(refresh)).isTrue();
        assertThat(jwtService.isValidAccessToken(refresh)).isFalse();
        assertThat(jwtService.extractUsername(access)).isEqualTo("alice");
        assertThat(jwtService.extractTokenType(access)).isEqualTo("access");
        assertThat(jwtService.getExpirationMs()).isEqualTo(3600000L);
        assertThat(jwtService.isValidAccessToken("invalid.token.here")).isFalse();
        assertThat(jwtService.isValidRefreshToken("invalid.token.here")).isFalse();
    }

    @Test
    void jwtServiceRejectsExpiredToken() {
        JwtService expiredJwt = new JwtService(
                "EnterpriseLmsSuperSecretJwtKeyForSigningTokensAtLeast256BitsLong2026!", -1000L, -1000L);
        CustomUserDetails details = TestFixtures.details(TestFixtures.user(1L, "bob", Role.LEARNER));

        assertThat(expiredJwt.isValidAccessToken(expiredJwt.generateAccessToken(details))).isFalse();
        assertThat(expiredJwt.isValidRefreshToken(expiredJwt.generateRefreshToken(details))).isFalse();
    }

    @Test
    void customUserDetailsServiceLoadsByUsernameOrEmail() {
        User user = TestFixtures.user(2L, "elena", Role.ADMIN);
        when(userRepository.findByUsername("elena")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("elena@lms.local")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("elena@lms.local")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("missing")).thenReturn(Optional.empty());

        CustomUserDetails byUsername = (CustomUserDetails) userDetailsService.loadUserByUsername("elena");
        assertThat(byUsername.getEmail()).isEqualTo("elena@lms.local");
        assertThat(byUsername.getAuthorities()).hasSize(1);
        assertThat(byUsername.isEnabled()).isTrue();
        assertThat(byUsername.getPassword()).isEqualTo("$2a$10$hashed");

        assertThat(userDetailsService.loadUserByUsername("elena@lms.local").getUsername()).isEqualTo("elena");
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void securityUtilsReturnsCurrentUserOrThrows() {
        assertThatThrownBy(SecurityUtils::currentUser).isInstanceOf(ForbiddenOperationException.class);

        CustomUserDetails details = TestFixtures.details(TestFixtures.user(5L, "alex", Role.LEARNER));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));

        assertThat(SecurityUtils.currentUser().getUsername()).isEqualTo("alex");
    }
}
