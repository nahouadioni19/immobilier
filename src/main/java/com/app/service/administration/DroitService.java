package com.app.service.administration;

import static java.util.stream.Collectors.toSet;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.app.entities.administration.DroitAcces;
import com.app.entities.administration.Menu;
import com.app.entities.administration.Typerole;
import com.app.enums.ActionMenu;
import com.app.exceptions.BusinessException;
import com.app.repositories.administration.AssignationRepository;
import com.app.repositories.administration.DroitAccesRepository;
import com.app.repositories.administration.MenuRepository;
import com.app.repositories.administration.TyperoleRepository;

import lombok.RequiredArgsConstructor;

@Service("droits")
@RequiredArgsConstructor
public class DroitService {

    private final MenuRepository menuRepo;
    private final DroitAccesRepository droitRepo;
    private final TyperoleRepository typeRoleRepo;
    private final AssignationRepository assignationRepo;
    private final AssignationService assignationService;
    
    public record LigneMatrice(Integer menuId, String groupe, String libelle) {}

    private static String cle(Integer menuId, ActionMenu a) {
        return menuId + ":" + a.name();
    }

    /**
     * Utilisable en SpEL / Thymeleaf : @droits.can('BAIL','CREATE')
     * Lit les autorités chargées à la connexion (MENU_<CODE>:<ACTION>).
     */
    public boolean can(String menuCode, String action) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        String wanted = "MENU_" + menuCode.toUpperCase() + ":" + action;
        return auth.getAuthorities().stream()
                .anyMatch(a -> wanted.equals(a.getAuthority()));
    }

    // -----------------------
    // Matrice des droits
    // -----------------------

    /** Remplace les droits du type de rôle par ceux demandés (format "menuId:ACTION"). */
    @Transactional
    public void remplacer(Integer typeRoleId, Collection<String> demandes) {
        Typerole typeRole = typeRoleRepo.findById(typeRoleId)
            .orElseThrow(() -> new BusinessException("Type de rôle introuvable"));

        Set<Integer> menusValides = menuRepo.findByActifTrueOrderByOrdre().stream()
            .map(Menu::getId).collect(toSet());

        // Valeurs invalides ignorées ; toute action implique VIEW
        Set<String> voulus = new HashSet<>();
        for (String s : demandes == null ? List.<String>of() : demandes) {
            String[] p = s.split(":");
            if (p.length != 2) continue;
            try {
                Integer menuId = Integer.valueOf(p[0]);
                ActionMenu action = ActionMenu.valueOf(p[1]);
                if (!menusValides.contains(menuId)) continue;
                voulus.add(cle(menuId, action));
                voulus.add(cle(menuId, ActionMenu.VIEW));
            } catch (IllegalArgumentException ignored) { }
        }

        // Suppression : orphanRemoval supprime les lignes retirées de la liste
        typeRole.getDroits().removeIf(d -> !voulus.contains(cle(d.getMenu().getId(), d.getAction())));

        // Ajout : seulement ce qui manque
        Set<String> existants = typeRole.getDroits().stream()
            .map(d -> cle(d.getMenu().getId(), d.getAction()))
            .collect(toSet());

        for (String k : voulus) {
            if (existants.contains(k)) continue;
            String[] p = k.split(":");
            DroitAcces d = new DroitAcces();
            d.setMenu(menuRepo.getReferenceById(Integer.valueOf(p[0])));
            d.setAction(ActionMenu.valueOf(p[1]));
            typeRole.addDroit(d);
        }

        rafraichirSessionsApresCommit(typeRoleId);
    }

    @Transactional(readOnly = true)
    public Set<String> cles(Integer typeRoleId) {
        return droitRepo.findAvecMenuByTypeRoleId(typeRoleId).stream()
            .map(d -> cle(d.getMenu().getId(), d.getAction()))
            .collect(toSet());
    }

    /** Copie les droits d'un type existant vers un autre. */
    @Transactional
    public void copier(Integer sourceId, Integer cibleId) {
        remplacer(cibleId, cles(sourceId));
    }

    /** Les utilisateurs concernés devront se reconnecter ; on le fait après le commit. */
    private void rafraichirSessionsApresCommit(Integer typeRoleId) {
        List<String> users = assignationRepo.usernamesParTypeRole(typeRoleId);
        Runnable action = () -> users.forEach(assignationService::refreshSessions);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { action.run(); }
            });
        } else {
            action.run();
        }
    }
    
    /** Lignes de la matrice : uniquement les feuilles (un groupe se déduit de ses enfants). */
    @Transactional(readOnly = true)
    public List<LigneMatrice> lignes() {
        List<Menu> all = menuRepo.findByActifTrueOrderByOrdre();
        Set<Integer> parents = all.stream()
            .filter(m -> m.getParent() != null)
            .map(m -> m.getParent().getId())
            .collect(toSet());

        return all.stream()
            .filter(m -> !parents.contains(m.getId()))
            .sorted(Comparator
                .comparingInt((Menu m) -> m.getParent() == null ? m.getOrdre() : m.getParent().getOrdre())
                .thenComparingInt(Menu::getOrdre))
            .map(m -> new LigneMatrice(m.getId(),
                m.getParent() == null ? "Général" : m.getParent().getLibelle(),
                m.getLibelle()))
            .toList();
    }
}