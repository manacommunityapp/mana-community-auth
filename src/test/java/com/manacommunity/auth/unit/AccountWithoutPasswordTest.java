package com.manacommunity.auth.unit;

import com.manacommunity.auth.repository.CommunityRepository;
import com.manacommunity.auth.service.RoleService;
import com.manacommunity.auth.support.TestDataBuilder;
import com.manacommunity.auth.user.dto.AdminCreateUserRequest;
import com.manacommunity.auth.user.service.impl.AdminUserServiceImpl;
import com.manacommunity.common.exception.ManaCommunityException;
import com.manacommunity.common.repository.RolePermissionRepository;
import com.manacommunity.common.security.AuditLogService;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** An account created without a password must not open with one that anybody else could know. */
@ExtendWith(MockitoExtension.class)
class AccountWithoutPasswordTest {

    @Mock AppUserRepository userRepository;
    @Mock CommunityRepository communityRepository;
    @Mock RoleService roleService;
    @Mock RolePermissionRepository rolePermissionRepo;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuditLogService auditLog;
    @InjectMocks AdminUserServiceImpl service;

    @BeforeEach
    void society() {
        when(communityRepository.findById(1L)).thenReturn(Optional.of(TestDataBuilder.community(1L, "HERE")));
        lenient().when(roleService.findOrCreateRole(any(), any())).thenReturn(TestDataBuilder.adminRole());
        lenient().when(userRepository.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void everyAccountGetsItsOwnLongRandomPassword() {
        service.createUser(request(null));
        service.createUser(request("  "));

        ArgumentCaptor<CharSequence> passwords = ArgumentCaptor.forClass(CharSequence.class);
        verify(passwordEncoder, times(2)).encode(passwords.capture());
        assertThat(passwords.getAllValues()).doesNotHaveDuplicates()
                // BCrypt reads no more than 72 bytes.
                .allSatisfy(password -> assertThat(password).hasSizeBetween(32, 72));
    }

    @Test
    void aPasswordTheAdminTypedIsUsedAndStillChecked() {
        service.createUser(request("Violet-Kettle-Orbit-58"));
        verify(passwordEncoder).encode("Violet-Kettle-Orbit-58");

        assertThatThrownBy(() -> service.createUser(request("Password123!"))).isInstanceOf(ManaCommunityException.class);
        verify(passwordEncoder, never()).encode("Password123!");
    }

    private static AdminCreateUserRequest request(String password) {
        AdminCreateUserRequest request = new AdminCreateUserRequest();
        request.setFirstName("Asha");
        request.setLastName("Rao");
        request.setEmail("asha@example.test");
        request.setPhone("9000000001");
        request.setCommunityId(1L);
        request.setPassword(password);
        return request;
    }
}
