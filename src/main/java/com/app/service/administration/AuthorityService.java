package com.app.service.administration;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.entities.administration.Assignation;
import com.app.entities.administration.Menu;
import com.app.entities.administration.Role;
import com.app.enums.ActionMenu;
import com.app.repositories.administration.AssignationRepository;
import com.app.repositories.administration.DroitAccesRepository;
import com.app.repositories.administration.MenuRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthorityService {

    private final AssignationRepository assignationRepo;
    private final DroitAccesRepository droitRepo;
    private final MenuRepository menuRepo;

    public static String menuAuthority(String menuCode, ActionMenu action) {
        return "MENU_" + menuCode.toUpperCase() + ":" + action.name();
    }

    /** Rôles valides (courant + période) et droits de menu associés, lus en base. */
    @Transactional(readOnly = true)
    public Set<GrantedAuthority> loadAuthorities(Integer userId) {
        List<Assignation> assignations = assignationRepo.findValides(userId, LocalDate.now());

        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        Set<Integer> typeRoleIds = new HashSet<>();

        for (Assignation a : assignations) {
            Role role = a.getRole();
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode().toUpperCase()));
            typeRoleIds.add(role.getTypeRole().getId());
        }

        if (!typeRoleIds.isEmpty()) {
            droitRepo.findByTypeRoles(typeRoleIds).forEach(d ->
                authorities.add(new SimpleGrantedAuthority(
                    menuAuthority(d.getMenu().getCode(), d.getAction()))));
        }
        return authorities;
    }

    /** Pour l'admin technique : toutes les actions sur tous les menus actifs. */
    @Transactional(readOnly = true)
    public Set<GrantedAuthority> loadAllAuthorities() {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        for (Menu m : menuRepo.findByActifTrueOrderByOrdre()) {
            for (ActionMenu action : ActionMenu.values()) {
                authorities.add(new SimpleGrantedAuthority(menuAuthority(m.getCode(), action)));
            }
        }
        return authorities;
    }
}