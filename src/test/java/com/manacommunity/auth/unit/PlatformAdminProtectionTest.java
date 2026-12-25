package com.manacommunity.auth.unit;

import com.manacommunity.auth.controller.RolePermissionController;
import com.manacommunity.auth.service.CommunityModuleService;
import com.manacommunity.auth.service.RolePermissionService;
import com.manacommunity.auth.service.RoleService;
import com.manacommunity.auth.support.TestDataBuilder;
import com.manacommunity.auth.user.controller.UserController;
import com.manacommunity.auth.user.dto.AdminCreateUserRequest;
import com.manacommunity.auth.user.service.AdminUserService;
import com.manacommunity.auth.user.service.LoggedInUserService;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.repository.RolePermissionRepository;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.security.UserPrincipal;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Only a platform admin can make a platform admin, or change the account of one. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlatformAdminProtectionTest {

    private static final long HERE = 1L, CALLER = 9L, PERSON = 5L;

    @Mock LoggedInUserService loggedInUserService;
    @Mock RolePermissionRepository rolePermissionRepo;
    @Mock RoleService roleService;
    @Mock CommunityModuleService communityModuleService;
    @Mock AppUserRepository appUserRepo;
    @Mock AdminUserService adminUserService;
    @Mock RolePermissionService rolePermissionService;

    private UserController users;
    private RolePermissionController roles;

    @BeforeEach
    void setUp() {
        users = new UserController(loggedInUserService, rolePermissionRepo, roleService, communityModuleService,
                appUserRepo, adminUserService);
        roles = new RolePermissionController(rolePermissionService, loggedInUserService, roleService, appUserRepo);
        when(roleService.findOrCreateRole(anyString(), anyLong())).thenReturn(TestDataBuilder.adminRole());
        AppUser created = person("MEMBER");
        when(adminUserService.createUser(any())).thenReturn(created);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SUPER_ADMIN", "super_admin", "ROLE_SUPER_ADMIN", " Super Admin ", "super-admin",
            "ADMIN, SUPER_ADMIN", "SuperAdministrator"})
    void aSocietyAdminCannotGiveOutPlatformAdmin(String role) {
        UserPrincipal admin = callerIs("ADMIN", HERE);
        AppUser person = person("MEMBER");
        refused(() -> users.updateUserRole(PERSON, Map.of("role", role), admin));
        refused(() -> users.createUser(newUser(role), admin));
        refused(() -> roles.updateRolePermissions(role, List.of("Anything"), null, admin));
        refused(() -> roles.updateRolePermissions(role, List.of("Anything"), PERSON, admin));
        refused(() -> roles.createRole(Map.of("name", role), admin));
        assertThat(person.getRole()).isEqualTo("MEMBER");
        nothingWasChanged();
    }

    @ParameterizedTest
    @ValueSource(strings = {"SUPER_ADMIN", "ROLE_SUPER_ADMIN", "ADMIN, SUPER_ADMIN"})
    void aSocietyAdminCannotTouchAPlatformAdminsAccount(String storedRole) {
        UserPrincipal admin = callerIs("ADMIN", HERE);
        person(storedRole);
        refused(() -> users.updateUserRole(PERSON, Map.of("role", "MEMBER"), admin));
        refused(() -> users.toggleUserStatus(PERSON, admin));
        refused(() -> users.updateUserKycStatus(PERSON, Map.of("status", "REJECTED"), admin));
        refused(() -> users.getUserById(PERSON, admin));
        refused(() -> roles.updateRolePermissions("MEMBER", List.of(), PERSON, admin));
        nothingWasChanged();
    }

    @Test
    void anAdminWithoutASocietyHasNoPlatformRights() {
        UserPrincipal admin = callerIs("ADMIN", null);
        AdminCreateUserRequest request = newUser("MEMBER");
        request.setCommunityId(2L);
        refused(() -> users.createUser(request, admin));
        refused(() -> roles.updateRolePermissions("ADMIN", List.of("Anything"), null, admin));
        refused(() -> roles.updateRolePermissions("MEMBER", List.of("Anything"), PERSON, admin));
        refused(() -> roles.getAllRolePermissions(admin));
        nothingWasChanged();
    }

    @Test
    void aVisitorsPersonalPermissionsCannotBeReplaced() {
        UserPrincipal admin = callerIs("ADMIN", HERE);
        person("MEMBER").setRoleCommunityId(2L);
        refused(() -> roles.updateRolePermissions("MEMBER", List.of(), PERSON, admin));
        nothingWasChanged();
    }

    @Test
    void aSocietyAdminStillManagesOrdinaryAccounts() {
        UserPrincipal admin = callerIs("ADMIN", HERE);
        AppUser person = person("MEMBER");
        users.updateUserRole(PERSON, Map.of("role", "ADMIN"), admin);
        assertThat(person.getRole()).isEqualTo("ADMIN");
        users.createUser(newUser("security"), admin);
        roles.updateRolePermissions("GUARD", List.of("Open Gate"), null, admin);
        verify(rolePermissionService).updateRolePermissions("GUARD", HERE, List.of("Open Gate"));
        roles.updateRolePermissions("MEMBER", List.of("Open Gate"), PERSON, admin);
        verify(rolePermissionService).updateUserPermissions(PERSON, "MEMBER", List.of("Open Gate"), HERE);
    }

    @Test
    void aPlatformAdminMayDoAllOfIt() {
        UserPrincipal platformAdmin = callerIs("SUPER_ADMIN", null);
        AppUser person = person("SUPER_ADMIN");
        users.toggleUserStatus(PERSON, platformAdmin);
        users.updateUserRole(PERSON, Map.of("role", "SUPER_ADMIN"), platformAdmin);
        assertThat(person.getRole()).isEqualTo("SUPER_ADMIN");
        users.createUser(newUser("SUPER_ADMIN"), platformAdmin);
        verify(adminUserService).createUser(any());
        roles.updateRolePermissions("SUPER_ADMIN", List.of("Anything"), null, platformAdmin);
        verify(rolePermissionService).updateRolePermissions("SUPER_ADMIN", null, List.of("Anything"));
    }

    private static void refused(ThrowingCallable request) {
        assertThatThrownBy(request).isInstanceOf(UnauthorizedActionException.class);
    }

    private void nothingWasChanged() {
        verify(appUserRepo, never()).save(any());
        verifyNoInteractions(adminUserService, rolePermissionService, roleService, rolePermissionRepo);
    }

    private UserPrincipal callerIs(String role, Long communityId) {
        AppUser caller = TestDataBuilder.appUser(CALLER, "caller@example.test", role);
        caller.setCommunity(communityId == null ? null : TestDataBuilder.community(communityId, "HERE"));
        when(loggedInUserService.resolve(any())).thenReturn(caller);
        return new UserPrincipal(CALLER, caller.getEmail(), null, List.of(), caller);
    }

    private AppUser person(String role) {
        AppUser person = TestDataBuilder.appUser(PERSON, "p@example.test", role);
        person.setCommunity(TestDataBuilder.community(HERE, "HERE"));
        when(appUserRepo.findById(PERSON)).thenReturn(Optional.of(person));
        return person;
    }

    private static AdminCreateUserRequest newUser(String role) {
        AdminCreateUserRequest request = new AdminCreateUserRequest();
        request.setRole(role);
        return request;
    }
}
