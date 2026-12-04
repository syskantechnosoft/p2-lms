package com.lms.enterprise.modules.users.service;

import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.users.dto.CreateUserRequest;
import com.lms.enterprise.modules.users.dto.UpdateUserRequest;
import com.lms.enterprise.modules.users.dto.UserResponse;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role role, Boolean active, String search) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return userRepository.searchUsers(role, active, normalizedSearch)
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id, CustomUserDetails actor) {
        if (actor.getRole() != Role.ADMIN && !actor.getId().equals(id)) {
            throw new ForbiddenOperationException("You can only view your own user profile");
        }
        return UserResponse.from(findEntityById(id));
    }

    public UserResponse createUser(CreateUserRequest request, CustomUserDetails actor) {
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new ConflictException("Username already exists: " + request.username());
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new ConflictException("Email already exists: " + request.email());
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setDepartment(request.department());
        user.setBio(request.bio());
        user.setActive(true);

        User saved = userRepository.save(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CREATE_USER",
                "USER", String.valueOf(saved.getId()), "Created user " + saved.getUsername() + " with role " + saved.getRole());
        return UserResponse.from(saved);
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request, CustomUserDetails actor) {
        boolean isAdmin = actor.getRole() == Role.ADMIN;
        if (!isAdmin && !actor.getId().equals(id)) {
            throw new ForbiddenOperationException("You can only update your own profile");
        }

        User user = findEntityById(id);

        if (request.email() != null && !request.email().isBlank()) {
            String normalizedEmail = request.email().trim().toLowerCase();
            if (!normalizedEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(normalizedEmail)) {
                throw new ConflictException("Email already exists: " + normalizedEmail);
            }
            user.setEmail(normalizedEmail);
        }
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }
        if (request.department() != null) {
            user.setDepartment(request.department());
        }
        if (request.bio() != null) {
            user.setBio(request.bio());
        }
        if (request.role() != null) {
            if (!isAdmin) {
                throw new ForbiddenOperationException("Only ADMIN can change user role");
            }
            user.setRole(request.role());
        }
        if (request.active() != null) {
            if (!isAdmin) {
                throw new ForbiddenOperationException("Only ADMIN can change user status");
            }
            user.setActive(request.active());
        }

        User saved = userRepository.save(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "UPDATE_USER",
                "USER", String.valueOf(saved.getId()), "Updated user " + saved.getUsername());
        return UserResponse.from(saved);
    }

    public UserResponse updateStatus(Long id, boolean active, CustomUserDetails actor) {
        if (actor.getId().equals(id) && !active) {
            throw new ForbiddenOperationException("Administrators cannot deactivate their own account");
        }
        User user = findEntityById(id);
        user.setActive(active);
        User saved = userRepository.save(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(),
                active ? "ACTIVATE_USER" : "DEACTIVATE_USER",
                "USER", String.valueOf(saved.getId()), "Set active=" + active + " for " + saved.getUsername());
        return UserResponse.from(saved);
    }

    public UserResponse updateRole(Long id, Role role, CustomUserDetails actor) {
        User user = findEntityById(id);
        user.setRole(role);
        User saved = userRepository.save(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CHANGE_ROLE",
                "USER", String.valueOf(saved.getId()), "Changed role to " + role + " for " + saved.getUsername());
        return UserResponse.from(saved);
    }

    public void deleteUser(Long id, CustomUserDetails actor) {
        if (actor.getId().equals(id)) {
            throw new ForbiddenOperationException("Administrators cannot delete their own account");
        }
        User user = findEntityById(id);
        userRepository.delete(user);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DELETE_USER",
                "USER", String.valueOf(id), "Deleted user " + user.getUsername());
    }

    @Transactional(readOnly = true)
    public User findEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
