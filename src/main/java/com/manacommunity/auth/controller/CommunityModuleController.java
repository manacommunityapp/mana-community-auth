package com.manacommunity.auth.controller;

import com.manacommunity.auth.dto.CommunityModuleBulkRequest;
import com.manacommunity.auth.dto.CommunityModuleResponse;
import com.manacommunity.auth.service.CommunityModuleService;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community-modules")
@RequiredArgsConstructor
public class CommunityModuleController {

    private final CommunityModuleService communityModuleService;

    private static void assertCommunityAccess(UserPrincipal principal, Long communityId) {
        if (principal == null) {
            throw new UnauthorizedActionException("Authentication required");
        }
        boolean isSuperAdmin = principal.getAuthorities() != null && principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority()));
        if (!isSuperAdmin && (principal.getCommunityId() == null || !principal.getCommunityId().equals(communityId))) {
            throw new UnauthorizedActionException("Access denied: cannot view modules for another community");
        }
    }

    @GetMapping("/{communityId}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','COMMUNITY_ADMIN')")
    public ResponseEntity<List<CommunityModuleResponse>> getModules(
            @PathVariable Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        assertCommunityAccess(principal, communityId);
        return ResponseEntity.ok(communityModuleService.getModulesForCommunity(communityId));
    }

    @GetMapping("/{communityId}/keys")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<String>> getEnabledKeys(
            @PathVariable Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        assertCommunityAccess(principal, communityId);
        return ResponseEntity.ok(communityModuleService.getEnabledModuleKeys(communityId));
    }

    @PutMapping("/{communityId}/toggle")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<CommunityModuleResponse> toggleModule(
            @PathVariable Long communityId,
            @RequestBody Map<String, Object> body) {
        String moduleKey = (String) body.get("moduleKey");
        boolean enabled = (Boolean) body.getOrDefault("enabled", true);
        return ResponseEntity.ok(communityModuleService.toggleModule(communityId, moduleKey, enabled));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<CommunityModuleResponse>> bulkUpdate(
            @Valid @RequestBody CommunityModuleBulkRequest request) {
        return ResponseEntity.ok(communityModuleService.bulkUpdate(request));
    }

    @PostMapping("/{communityId}/initialize")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> initializeModules(@PathVariable Long communityId) {
        communityModuleService.initializeModulesForCommunity(communityId);
        return ResponseEntity.ok().build();
    }
}
