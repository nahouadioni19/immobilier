package com.app.service.administration;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Lazy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.entities.administration.Assignation;
import com.app.entities.administration.Role;
import com.app.entities.administration.Utilisateur;
import com.app.exceptions.BusinessException;
import com.app.repositories.administration.AssignationRepository;
import com.app.repositories.administration.RoleRepository;
import com.app.repositories.administration.UtilisateurRepository;
import com.app.service.base.BaseService;

@Service
@Transactional(readOnly = true)
public class AssignationService extends BaseService<Assignation> {

    private static final LocalDate FIN_SENTINELLE = LocalDate.of(9999, 12, 31);

    private final AssignationRepository repo;
    private final UtilisateurRepository userRepo;
    private final RoleRepository roleRepo;
    private final SessionRegistry sessionRegistry;
    private final RoleService roleService;

    public AssignationService(AssignationRepository repo,
                              UtilisateurRepository userRepo,
                              RoleRepository roleRepo,
                              SessionRegistry sessionRegistry,
                              @Lazy RoleService roleService) {
        this.repo = repo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.sessionRegistry = sessionRegistry;
        this.roleService = roleService;
    }

    @Override
    public JpaRepository<Assignation, Integer> getRepository() {
        return repo;
    }

    // -----------------------
    // Lecture
    // -----------------------

    public Optional<Assignation> getAssignationCourante(Utilisateur utilisateur) {
        return repo.findFirstByUtilisateurAndCourantTrue(utilisateur);
    }

    public boolean hasRole(Utilisateur utilisateur, String roleCode) {
        return getAssignationCourante(utilisateur)
                .map(assign -> roleCode.equalsIgnoreCase(assign.getRole().getCode()))
                .orElse(false);
    }

    /** Toutes les assignations valides aujourd'hui (courant + période). */
    public List<Assignation> getAssignationsValides(Integer userId) {
        return repo.findValides(userId, LocalDate.now());
    }

    // -----------------------
    // Écriture
    // -----------------------

    @Transactional
    public Assignation affecter(Integer userId, Integer roleId, LocalDate debut, LocalDate fin) {
        LocalDate d = debut != null ? debut : LocalDate.now();
        LocalDate f = fin != null ? fin : FIN_SENTINELLE;
        if (f.isBefore(d)) {
            throw new BusinessException("La date de fin précède la date de début");
        }

        Utilisateur u = userRepo.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable"));
        Role r = roleRepo.findById(roleId)
                .orElseThrow(() -> new BusinessException("Rôle introuvable"));

        if (!roleService.peutAssigner(r.getCode())) {
            throw new BusinessException("Vous n'êtes pas autorisé à attribuer le rôle " + r.getCode());
        }

        if (repo.existsChevauchement(userId, roleId, d, f)) {
            throw new BusinessException("Ce rôle est déjà assigné sur cette période");
        }

        Assignation a = new Assignation(r, u, true);
        a.setDateDebut(d);
        a.setDateFin(f);
        u.addAssignation(a);          // garde les deux côtés de la relation cohérents
        a = repo.save(a);

        refreshSessions(u.getUsername());
        return a;
    }

    @Transactional
    public void retirer(Integer userId, Integer assignationId) {
        Assignation a = repo.findById(assignationId)
                .orElseThrow(() -> new BusinessException("Assignation introuvable"));

        if (!a.getUtilisateur().getId().equals(userId)) {
            throw new BusinessException("Cette assignation n'appartient pas à l'utilisateur");
        }

        // Clôture plutôt que suppression : l'historique est conservé (@Audited)
        LocalDate hier = LocalDate.now().minusDays(1);
        a.setDateFin(hier.isBefore(a.getDateDebut()) ? a.getDateDebut() : hier);
        a.setCourant(false);

        refreshSessions(a.getUtilisateur().getUsername());
    }

    /** Force la relecture des droits à la prochaine requête de l'utilisateur concerné. */
    public void refreshSessions(String username) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(p -> p instanceof UserDetails ud && ud.getUsername().equalsIgnoreCase(username))
                .flatMap(p -> sessionRegistry.getAllSessions(p, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}