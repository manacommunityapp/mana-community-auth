package com.manacommunity.auth.user.service;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.model.AppUser;

import java.util.Arrays;
import java.util.Locale;

/**
 * Who may change whose account, by the same rules as the monolith's {@code AccessRules}: nobody below a platform
 * administrator may touch a platform administrator, make one, or reach into another society.
 */
public final class AccountRules {

    private AccountRules() {
    }

    public static boolean isPlatformAdmin(AppUser user) {
        return user != null && user.hasRole("SUPER_ADMIN");
    }

    /** The society the caller works in: null, meaning all of them, only for a platform administrator. */
    public static Long societyOf(AppUser caller) {
        if (isPlatformAdmin(caller)) {
            return null;
        }
        if (caller.getCommunity() == null) {
            throw new UnauthorizedActionException("Your account does not belong to a community.");
        }
        return caller.getCommunity().getId();
    }

    /** Refuses unless the caller may look into and change this account. */
    public static void requireMayManage(AppUser caller, AppUser target) {
        Long society = societyOf(caller);
        if (society == null) {
            return;
        }
        if (target.getCommunity() == null || !society.equals(target.getCommunity().getId())) {
            throw new UnauthorizedActionException("Access denied: user belongs to another community.");
        }
        if (isPlatformAdmin(target)) {
            throw new UnauthorizedActionException("Only a platform administrator can manage this account.");
        }
    }

    /** An account has one set of roles. Replacing it from a society it is only visiting would strip its own. */
    public static void requireRolesHeldHere(AppUser caller, AppUser target) {
        if (!isPlatformAdmin(caller) && target.getCommunity() != null
                && target.isAwayFrom(target.getCommunity().getId())) {
            throw new UnauthorizedActionException("This account's roles are held in another community.");
        }
    }

    /** Only a platform administrator can hand out, create or redefine the platform administrator role. */
    public static void requireMayGrant(AppUser caller, String roles) {
        if (roles == null || isPlatformAdmin(caller)) {
            return;
        }
        // One value can carry several roles: the stored role text is split on commas.
        boolean platformRole = Arrays.stream(roles.split(","))
                .map(role -> role.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "").replaceFirst("^(ROLE)+", ""))
                .anyMatch(role -> role.equals("SUPERADMIN") || role.equals("SUPERADMINISTRATOR"));
        if (platformRole) {
            throw new UnauthorizedActionException("Only a platform administrator can give that role.");
        }
    }
}
