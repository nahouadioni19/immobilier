package com.app.controller.administration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;

import com.app.controller.common.Routes;
import com.app.entities.administration.Typerole;
import com.app.service.administration.TyperoleService;
import com.app.service.common.PaginationService;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(Routes.ROUTE_TYPEROLE)
public class TyperoleController {

    private final TyperoleService service;
    private final PaginationService paginationService;
    
    @Autowired
	private MessageSource messageSource;
    
    public TyperoleController(TyperoleService service, PaginationService paginationService) {
		this.service = service;
		this.paginationService = paginationService;
	}
    
    @PreAuthorize("@auth.canView(T(com.app.security.Menus).ADM_TYPE_ROLES)")
    @GetMapping
    public String listTypes(Model model, @RequestParam(defaultValue = "0") int page, HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName(); // utilisateur connecté (si besoin affichage)

        // Pagination via PaginationService
        Page<Typerole> typesPage = paginationService.getPage(service::findAll, page, 8);

        model.addAttribute("typesPage", typesPage);
        model.addAttribute("types", typesPage.getContent()); // la liste pour Thymeleaf
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", typesPage.getTotalPages());
        model.addAttribute("currentUri", request.getRequestURI());   

        return "administration/type-role/list";
    }
    
    // 🔹 Formulaire d’ajout
    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).ADM_TYPE_ROLES)")
    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("typerole", new Typerole());
        return "administration/type-role/form"; // --> templates/administration/typeRoles/form.html
    }
    
    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).ADM_TYPE_ROLES) or @auth.canEdit(T(com.app.security.Menus).ADM_TYPE_ROLES)")
    @PostMapping("/save")
	public String saveTyper(
	        @ModelAttribute  Typerole typerole,
	        RedirectAttributes redirectAttrs) {

	    boolean isNew = (typerole.getId() == null);

	    Typerole saved = service.saveTyperole(typerole); // ⚠️ ID généré ici

	    String successMessage = messageSource.getMessage(
	            isNew ? "success.enregistrement" : "success.modification",
	            null,
	            LocaleContextHolder.getLocale()
	    );

	    redirectAttrs.addFlashAttribute("successMessage", successMessage);

	    return "redirect:/type-roles?success";
	}
    
    
    
    // 🔹 Formulaire de modification
    @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).ADM_TYPE_ROLES)")
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model) {
        Typerole typeRole = service.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Type rôle non trouvé id=" + id));
        model.addAttribute("typerole", typeRole);
        return "administration/type-role/form";
    }

    // 🔹 Suppression
    @PreAuthorize("@auth.canDelete(T(com.app.security.Menus).ADM_TYPE_ROLES)")
    @GetMapping("/delete/{id}")
    public String delete(@PathVariable Integer id) {
    	service.delete(id);
        return "redirect:/type-roles?deleted";
    }
}
