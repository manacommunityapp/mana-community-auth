package com.manacommunity.auth.unit;

import com.manacommunity.auth.service.CommunityModuleService;
import com.manacommunity.auth.service.RoleService;
import com.manacommunity.auth.support.TestDataBuilder;
import com.manacommunity.auth.user.controller.UserController;
import com.manacommunity.auth.user.service.LoggedInUserService;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.repository.RolePermissionRepository;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** An admin gives roles for their own society only, also to somebody whose roles are held in another one. */
@ExtendWith(MockitoExtension.class)
class RoleAssignmentTest {

    private static final long HERE = 1L, ELSEWHERE = 2L;

    @Mock LoggedInUserService loggedInUserService;
    @Mock RolePermissionRepository rolePermissionRepo;
    @Mock RoleService roleService;
    @Mock CommunityModuleService communityModuleService;
    @Mock AppUserRepository appUserRepo;
    @InjectMocks UserController controller;

    private final AppUser person = TestDataBuilder.appUser(5L, "p@example.test", "MEMBER");

    @BeforeEach
    void inThisSociety() {
        person.setCommunity(TestDataBuilder.community(HERE, "HERE"));
        when(appUserRepo.findById(5L)).thenReturn(Optional.of(person));
        lenient().when(roleService.findOrCreateRole("ADMIN", HERE)).thenReturn(TestDataBuilder.adminRole());
    }

    @Test
    void aRoleIsRecordedForTheSocietyItIsGivenIn() {
        assign("ADMIN");
        assertThat(person.getRoleCommunityId()).isEqualTo(HERE);
        person.setCommunity(TestDataBuilder.community(ELSEWHERE, "ELSEWHERE"));
        assertThat(person.getRoleNames()).isEqualTo(List.of("USER"));
    }

    @Test
    void aVisitorsRolesInTheirOwnSocietyCannotBeReplaced() {
        person.setRoleCommunityId(ELSEWHERE);
        assertThatThrownBy(() -> assign("ADMIN")).isInstanceOf(UnauthorizedActionException.class)
                .hasMessageContaining("This account's roles are held in another community.");
        verify(appUserRepo, never()).save(any());
        person.setCommunity(TestDataBuilder.community(ELSEWHERE, "ELSEWHERE"));
        assertThat(person.getRoleNames()).isEqualTo(List.of("MEMBER"));
    }

    @Test
    void aPlatformAdminMayMoveARoleToTheCurrentSociety() {
        person.setRoleCommunityId(ELSEWHERE);
        assign("SUPER_ADMIN");
        assertThat(person.getRoleCommunityId()).isEqualTo(HERE);
        assertThat(person.getRoleNames()).isEqualTo(List.of("ADMIN"));
    }

    private void assign(String callerRole) {
        AppUser caller = TestDataBuilder.appUser(9L, "caller@example.test", callerRole);
        caller.setCommunity(TestDataBuilder.community(HERE, "HERE"));
        when(loggedInUserService.resolve(any())).thenReturn(caller);
        controller.updateUserRole(5L, Map.of("role", "ADMIN"),
                new UserPrincipal(9L, caller.getEmail(), null, List.of(), caller));
    }
}
