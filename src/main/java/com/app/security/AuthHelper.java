package com.app.security;

import java.util.Arrays;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.app.enums.ActionMenu;

@Component("auth")
public class AuthHelper {

    /** Construit l'autorité : MENU_<CODE>:<ACTION> (même format que AuthorityService). */
    public static String of(String menuCode, ActionMenu action) {
        return "MENU_" + menuCode.toUpperCase() + ":" + action.name();
    }
    
    public static String menuAuthority(String menuCode, ActionMenu action) {
        return AuthHelper.of(menuCode, action);
    }

    private boolean has(String menuCode, ActionMenu action) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated()) return false;
        String needed = of(menuCode, action);
        return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals(needed));
    }

    public boolean can(String menuCode, String action) {
        try {
            return has(menuCode, ActionMenu.valueOf(action.toUpperCase()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Vrai si l'utilisateur a au moins une des actions. */
    public boolean canAny(String menuCode, String... actions) {
        return Arrays.stream(actions).anyMatch(a -> can(menuCode, a));
    }

    public boolean canView(String m)   { return can(m, "VIEW"); }
    public boolean canCreate(String m) { return can(m, "CREATE"); }
    public boolean canEdit(String m)   { return can(m, "EDIT"); }
    public boolean canDelete(String m) { return can(m, "DELETE"); }
    public boolean canValidate(String m) { return can(m, "VALIDATE"); }
    public boolean canPrint(String m) { return can(m, "PRINT"); }
    public boolean canTransmit(String m) { return can(m, "TRANSMIT"); }
    public boolean canReturn(String m) { return can(m, "RETURN"); }
}