package com.lms.enterprise.modules.auth.service;

import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.auth.dto.*;
import com.lms.enterprise.modules.users.dto.UserResponse;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import com.lms.enterprise.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.auditLogService = auditLogService;
    }

    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username already taken: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered: " + email);
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setDepartment(request.department());
        user.setRole(Role.LEARNER);
        user.setActive(true);

        User saved = userRepository.save(user);
        CustomUserDetails details = new CustomUserDetails(saved);

        auditLogService.record(saved.getUsername(), saved.getRole().name(), "REGISTER",
                "USER", String.valueOf(saved.getId()), "Self-registered new learner account");

        return buildAuthResponse(saved, details);
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.usernameOrEmail().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, request.password())
        );

        User user = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier.toLowerCase()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.isActive()) {
            throw new BadCredentialsException("Account is deactivated");
        }

        CustomUserDetails details = new CustomUserDetails(user);
        auditLogService.record(user.getUsername(), user.getRole().name(), "LOGIN",
                "AUTH", String.valueOf(user.getId()), "User logged in via JWT");

        return buildAuthResponse(user, details);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.refreshToken();
        if (!jwtService.isValidRefreshToken(token)) {
            throw new BadRequestException("Invalid or expired refresh token");
        }
        String username = jwtService.extractUsername(token);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        if (!user.isActive()) {
            throw new BadRequestException("User account is deactivated");
        }
        CustomUserDetails details = new CustomUserDetails(user);
        return buildAuthResponse(user, details);
    }

    public void logout(CustomUserDetails actor) {
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "LOGOUT",
                "AUTH", String.valueOf(actor.getId()), "User logged out");
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(CustomUserDetails actor) {
        User user = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserResponse.from(user);
    }

    public void changePassword(CustomUserDetails actor, ChangePasswordRequest request) {
        User user = userRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CHANGE_PASSWORD",
                "AUTH", String.valueOf(user.getId()), "User changed password");
    }

    private AuthResponse buildAuthResponse(User user, CustomUserDetails details) {
        return new AuthResponse(
                jwtService.generateAccessToken(details),
                jwtService.generateRefreshToken(details),
                "Bearer",
                jwtService.getExpirationMs(),
                UserResponse.from(user)
        );
    }
}
