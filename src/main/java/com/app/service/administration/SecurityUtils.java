package com.app.service.administration;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.app.entities.administration.Typerole;
import com.app.entities.administration.Utilisateur;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static Utilisateur currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || !(auth.getPrincipal() instanceof Utilisateur u)) {
            return null;
        }
        return u;
    }

    /** Tous les types de rôle de l'utilisateur connecté (via Assignation -> Role -> Typerole). */
    public static List<Typerole> currentRoles() {
        Utilisateur u = currentUser();
        if (u == null || u.getAssignations() == null) return List.of();
        return u.getAssignations().stream()
                .map(a -> a.getRole())
                .filter(Objects::nonNull)
                .map(r -> r.getTypeRole())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /** Premier type de rôle (compatibilité). */
    public static Typerole currentTypeRole() {
        return currentRoles().stream().findFirst().orElse(null);
    }

    public static Set<Integer> currentRoleIds() {
        return currentRoles().stream()
                .map(Typerole::getId)
                .collect(Collectors.toSet());
    }

    public static boolean isSuperAdmin() {
        Utilisateur u = currentUser();
        return u != null && u.hasRole("SUPER_ADMIN");
    }
}