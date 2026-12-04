package com.lms.enterprise.modules.users;

import com.lms.enterprise.TestFixtures;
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
import com.lms.enterprise.modules.users.service.UserService;
import com.lms.enterprise.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private UserService userService;

    @Test
    void listAndGetUsersWithRbac() {
        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        User learner = TestFixtures.user(2L, "learner", Role.LEARNER);
        when(userRepository.searchUsers(null, null, null)).thenReturn(List.of(admin, learner));
        when(userRepository.findById(2L)).thenReturn(Optional.of(learner));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(userService.listUsers(null, null, "  ")).hasSize(2);
        assertThat(userService.getUserById(2L, TestFixtures.details(admin)).username()).isEqualTo("learner");
        assertThat(userService.getUserById(2L, TestFixtures.details(learner)).username()).isEqualTo("learner");
        assertThatThrownBy(() -> userService.getUserById(1L, TestFixtures.details(learner)))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> userService.getUserById(99L, TestFixtures.details(admin)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createUpdateStatusRoleDeleteUser() {
        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        CustomUserDetails adminDetails = TestFixtures.details(admin);
        User target = TestFixtures.user(2L, "trainer1", Role.TRAINER);
        CustomUserDetails targetDetails = TestFixtures.details(target);

        when(userRepository.existsByUsername("trainer1")).thenReturn(false);
        when(userRepository.existsByEmail("t1@lms.local")).thenReturn(false);
        when(passwordEncoder.encode("Pass@123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) u.setId(2L);
            return u;
        });

        UserResponse created = userService.createUser(
                new CreateUserRequest("trainer1", "t1@lms.local", "Pass@123", "Trainer One", Role.TRAINER, "CS", "Bio"),
                adminDetails);
        assertThat(created.role()).isEqualTo(Role.TRAINER);

        when(userRepository.existsByUsername("dup")).thenReturn(true);
        assertThatThrownBy(() -> userService.createUser(
                new CreateUserRequest("dup", "x@y.com", "123456", "Dup", Role.LEARNER, null, null), adminDetails))
                .isInstanceOf(ConflictException.class);

        when(userRepository.existsByUsername("ok")).thenReturn(false);
        when(userRepository.existsByEmail("dup@y.com")).thenReturn(true);
        assertThatThrownBy(() -> userService.createUser(
                new CreateUserRequest("ok", "dup@y.com", "123456", "Dup", Role.LEARNER, null, null), adminDetails))
                .isInstanceOf(ConflictException.class);

        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        assertThatThrownBy(() -> userService.updateUser(1L, new UpdateUserRequest("X", null, null, null, null, null), targetDetails))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> userService.updateUser(2L, new UpdateUserRequest(null, null, null, null, Role.ADMIN, null), targetDetails))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> userService.updateUser(2L, new UpdateUserRequest(null, null, null, null, null, false), targetDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        when(userRepository.existsByEmail("taken@lms.local")).thenReturn(true);
        assertThatThrownBy(() -> userService.updateUser(2L, new UpdateUserRequest(null, "taken@lms.local", null, null, null, null), adminDetails))
                .isInstanceOf(ConflictException.class);

        UserResponse updated = userService.updateUser(2L,
                new UpdateUserRequest("Updated Name", "newt1@lms.local", "Math", "New Bio", Role.ADMIN, false), adminDetails);
        assertThat(updated.fullName()).isEqualTo("Updated Name");
        assertThat(updated.role()).isEqualTo(Role.ADMIN);
        assertThat(updated.active()).isFalse();

        assertThatThrownBy(() -> userService.updateStatus(1L, false, adminDetails))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(userService.updateStatus(2L, true, adminDetails).active()).isTrue();
        assertThat(userService.updateRole(2L, Role.TRAINER, adminDetails).role()).isEqualTo(Role.TRAINER);

        assertThatThrownBy(() -> userService.deleteUser(1L, adminDetails))
                .isInstanceOf(ForbiddenOperationException.class);
        userService.deleteUser(2L, adminDetails);
        verify(userRepository).delete(target);
    }
}
