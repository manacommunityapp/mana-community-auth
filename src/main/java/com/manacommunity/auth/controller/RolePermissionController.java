package com.manacommunity.auth.controller;

import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.model.Role;
import com.manacommunity.common.user.repository.AppUserRepository;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.auth.user.service.AccountRules;
import com.manacommunity.auth.user.service.LoggedInUserService;
import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.auth.service.RolePermissionService;
import com.manacommunity.auth.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roles")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN')")
@RequiredArgsConstructor
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;
    private final LoggedInUserService loggedInUserService;
    private final RoleService roleService;
    private final AppUserRepository appUserRepo;

    /**
     * GET /api/roles/permissions
     * Returns all roles mapped to their active permission keys, scoped to the caller's community.
     */
    @GetMapping("/permissions")
    public ResponseEntity<Map<String, List<String>>> getAllRolePermissions(
            @AuthenticationPrincipal UserPrincipal principal) {
        Long communityId = AccountRules.societyOf(loggedInUserService.resolve(principal));
        return ResponseEntity.ok(rolePermissionService.getAllRolePermissions(communityId));
    }

    /**
     * PUT /api/roles/{role}/permissions
     * Overwrites permissions for a role (no userId) or for a specific user override (userId provided).
     */
    @PutMapping("/{role}/permissions")
    public ResponseEntity<Void> updateRolePermissions(
            @PathVariable String role,
            @RequestBody List<String> permissions,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {

        AppUser caller = loggedInUserService.resolve(principal);
        Long communityId = AccountRules.societyOf(caller);
        AccountRules.requireMayGrant(caller, role);
        if (userId != null) {
            AppUser target = appUserRepo.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", userId));
            AccountRules.requireMayManage(caller, target);
            AccountRules.requireRolesHeldHere(caller, target);
            rolePermissionService.updateUserPermissions(userId, role, permissions, communityId);
        } else {
            rolePermissionService.updateRolePermissions(role, communityId, permissions);
        }
        return ResponseEntity.ok().build();
    }

    /**
     * GET /api/roles
     * Returns a list of all roles.
     */
    @GetMapping
    public ResponseEntity<List<Role>> getRoles() {
        return ResponseEntity.ok(roleService.getAllRoles());
    }

    /**
     * POST /api/roles
     * Creates a new role.
     */
    @PostMapping
    public ResponseEntity<?> createRole(@RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        String roleName = body.get("name");
        AccountRules.requireMayGrant(loggedInUserService.resolve(principal), roleName);
        Role saved = roleService.createRole(roleName);
        return ResponseEntity.ok(saved);
    }
}
