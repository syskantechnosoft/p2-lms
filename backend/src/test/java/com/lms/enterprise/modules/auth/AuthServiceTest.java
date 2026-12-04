package com.lms.enterprise.modules.auth;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.auth.dto.*;
import com.lms.enterprise.modules.auth.service.AuthService;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import com.lms.enterprise.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private AuthService authService;

    @Test
    void registerCreatesLearnerAndReturnsTokens() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@lms.local")).thenReturn(false);
        when(passwordEncoder.encode("Pass@123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(jwtService.generateAccessToken(any())).thenReturn("acc");
        when(jwtService.generateRefreshToken(any())).thenReturn("ref");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse res = authService.register(new RegisterRequest("newuser", "NEW@lms.local", "Pass@123", "New User", "QA"));
        assertThat(res.accessToken()).isEqualTo("acc");
        assertThat(res.refreshToken()).isEqualTo("ref");
        assertThat(res.user().role()).isEqualTo(Role.LEARNER);
        assertThat(res.user().email()).isEqualTo("new@lms.local");
        verify(auditLogService).record(eq("newuser"), eq("LEARNER"), eq("REGISTER"), eq("USER"), eq("10"), anyString());
    }

    @Test
    void registerRejectsDuplicateUsernameOrEmail() {
        when(userRepository.existsByUsername("dup")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest("dup", "a@b.com", "123456", "Dup", null)))
                .isInstanceOf(ConflictException.class);

        when(userRepository.existsByUsername("ok")).thenReturn(false);
        when(userRepository.existsByEmail("dup@b.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest("ok", "dup@b.com", "123456", "Dup", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginSuccessAndInactiveUserRejected() {
        User active = TestFixtures.user(1L, "learner", Role.LEARNER);
        when(userRepository.findByUsername("learner")).thenReturn(Optional.of(active));
        when(jwtService.generateAccessToken(any())).thenReturn("acc");
        when(jwtService.generateRefreshToken(any())).thenReturn("ref");

        AuthResponse res = authService.login(new LoginRequest("learner", "Pass@123"));
        assertThat(res.tokenType()).isEqualTo("Bearer");
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

        User inactive = TestFixtures.user(2L, "disabled", Role.LEARNER);
        inactive.setActive(false);
        when(userRepository.findByUsername("disabled")).thenReturn(Optional.of(inactive));
        assertThatThrownBy(() -> authService.login(new LoginRequest("disabled", "Pass@123")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refreshValidatesTokenAndUserState() {
        User active = TestFixtures.user(1L, "learner", Role.LEARNER);
        when(jwtService.isValidRefreshToken("bad")).thenReturn(false);
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("bad")))
                .isInstanceOf(BadRequestException.class);

        when(jwtService.isValidRefreshToken("good")).thenReturn(true);
        when(jwtService.extractUsername("good")).thenReturn("learner");
        when(userRepository.findByUsername("learner")).thenReturn(Optional.of(active));
        when(jwtService.generateAccessToken(any())).thenReturn("newAcc");
        when(jwtService.generateRefreshToken(any())).thenReturn("newRef");

        AuthResponse res = authService.refresh(new RefreshTokenRequest("good"));
        assertThat(res.accessToken()).isEqualTo("newAcc");

        active.setActive(false);
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("good")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void changePasswordAndProfileAndLogout() {
        User user = TestFixtures.user(1L, "learner", Role.LEARNER);
        CustomUserDetails details = TestFixtures.details(user);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash())).thenReturn(false);
        when(passwordEncoder.matches("old", user.getPasswordHash())).thenReturn(true);
        when(passwordEncoder.encode("newPass1")).thenReturn("newHash");

        assertThatThrownBy(() -> authService.changePassword(details, new ChangePasswordRequest("wrong", "newPass1")))
                .isInstanceOf(BadRequestException.class);

        authService.changePassword(details, new ChangePasswordRequest("old", "newPass1"));
        assertThat(user.getPasswordHash()).isEqualTo("newHash");
        assertThat(authService.getCurrentUser(details).username()).isEqualTo("learner");

        authService.logout(details);
        verify(auditLogService).record(eq("learner"), eq("LEARNER"), eq("LOGOUT"), eq("AUTH"), eq("1"), anyString());

        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        User missing = TestFixtures.user(99L, "none", Role.LEARNER);
        assertThatThrownBy(() -> authService.getCurrentUser(TestFixtures.details(missing)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
