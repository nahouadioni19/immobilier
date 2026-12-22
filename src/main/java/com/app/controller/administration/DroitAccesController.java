package com.app.controller.administration;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.app.enums.ActionMenu;
import com.app.repositories.administration.TyperoleRepository;
import com.app.service.administration.DroitService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/administration/droits")
@RequiredArgsConstructor
public class DroitAccesController {

    private final DroitService droitService;
    private final TyperoleRepository typeRoleRepo;

    
    /*@PreAuthorize("@auth.canView(T(com.app.security.Menus).DROITS)")
    @GetMapping
    public String afficher(@RequestParam(required = false) Integer typeRoleId, Model model) {
        model.addAttribute("typesRole", typeRoleRepo.findAll());
        model.addAttribute("actions", ActionMenu.values());
        model.addAttribute("typeRoleId", typeRoleId);
        if (typeRoleId != null) {
            model.addAttribute("lignes", droitService.lignes());
            model.addAttribute("accordes", droitService.cles(typeRoleId));
        }
        return "administration/droits";
    }*/

    @PreAuthorize("@auth.canView(T(com.app.security.Menus).DROITS)")
    @GetMapping
    public String afficher(@RequestParam(required = false) Integer typeRoleId, Model model) {
        var types = typeRoleRepo.findAll();
        if (typeRoleId == null && !types.isEmpty()) {
            typeRoleId = types.get(0).getId();
        }
        model.addAttribute("typesRole", types);
        model.addAttribute("actions", ActionMenu.values());
        model.addAttribute("typeRoleId", typeRoleId);
        if (typeRoleId != null) {
            model.addAttribute("lignes", droitService.lignes());
            model.addAttribute("accordes", droitService.cles(typeRoleId));
        }
        return "administration/droits";
    }
    
    /*@PreAuthorize("hasAuthority('MENU_ADM_DROITS:EDIT')")*/
    @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).DROITS)")
    @PostMapping
    public String enregistrer(@RequestParam Integer typeRoleId,
                              @RequestParam(name = "droit", required = false) List<String> droits,
                              RedirectAttributes ra) {
        droitService.remplacer(typeRoleId, droits);
        ra.addFlashAttribute("succes", "Droits enregistrés. Les utilisateurs concernés devront se reconnecter.");
        return "redirect:/administration/droits?typeRoleId=" + typeRoleId;
    }
}