package com.app.controller.recouvre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.app.controller.common.Routes;
import com.app.controller.common.SetupPage;
import com.app.dto.ImmeubleDTO;
import com.app.entities.recouvre.Appartement;
import com.app.entities.recouvre.Immeuble;
import com.app.form.ImmeubForm;
import com.app.security.UserPrincipal;
import com.app.service.administration.UtilisateurService;
import com.app.service.recouvre.AppartementService;
import com.app.service.recouvre.ImmeubleService;

@Controller
@RequestMapping(Routes.ROUTE_IMMEUB)
public class ImmeubleController{

	private final ImmeubleService service;
	private final UtilisateurService utilisateurService;
	private final AppartementService appartementService;

    @Autowired
	private MessageSource messageSource;
    
    public ImmeubleController(ImmeubleService service, 
    			AppartementService appartementService, 
    			UtilisateurService utilisateurService) {
    	
        this.service = service;
        this.utilisateurService = utilisateurService;
        this.appartementService = appartementService;
    }

    @PreAuthorize("@auth.canView(T(com.app.security.Menus).PATRIMOINE)")
    @GetMapping
    public String listImmeubles(            
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String keyword,
            Model model) {

        Pageable pageable = PageRequest.of(page, 8, Sort.by("id").descending());

        Page<Immeuble> immeublesPage = service.searchPatrimoine(keyword, pageable);

        model.addAttribute("immeublesPage", immeublesPage);
        model.addAttribute("keyword", keyword);

        return "bailleur/patrimoine/list";
    }
    
    
 // FORMULAIRE CREATION
    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).PATRIMOINE)")
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        ImmeubForm form = new ImmeubForm();
        form.setImmeuble(new Immeuble()); // 🔹 Toujours initialiser pour éviter NPE
        form.getAppartements().add(new Appartement());
        
        model.addAttribute("immeubForm", form);
        model.addAttribute("utilisateurs", utilisateurService.findByAgentRecouvrement());

        return "bailleur/patrimoine/form";
    }
    
    // FORMULAIRE EDIT
    @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).PATRIMOINE)")
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Immeuble immeuble = service.findByIdAppartements(id).orElse(null);
                
        if (immeuble == null) {
            redirectAttributes.addFlashAttribute("error", "Immeuble introuvable");
            return "redirect:" + Routes.ROUTE_IMMEUB;
        }

        // ⚡ Préparer le formulaire
        ImmeubForm form = new ImmeubForm();
        form.setImmeuble(immeuble);

        // Copier les appartements existants
        form.setAppartements(immeuble.getAppartements() != null
                ? new ArrayList<>(immeuble.getAppartements())
                : new ArrayList<>());

        model.addAttribute("immeubForm", form);
        model.addAttribute("utilisateurs", utilisateurService.findByAgentRecouvrement());

        // 🔹 Préparer le bailleur pour Select2
        if (immeuble.getBailleur() != null) {
            model.addAttribute("currentBailleur", immeuble.getBailleur());
        }

        return "bailleur/patrimoine/form";
    }
    
    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).PATRIMOINE) or @auth.canEdit(T(com.app.security.Menus).PATRIMOINE)")
    @PostMapping("/save")
    public String saveImmeuble(@ModelAttribute ImmeubForm form,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {

        try {

            // 🔒 Vérification basique
            if (form == null || form.getImmeuble() == null) {
                redirectAttributes.addFlashAttribute("error", "Formulaire invalide");
                return "redirect:" + Routes.ROUTE_IMMEUB + "/create";
            }

            boolean isNew = (form.getImmeuble().getId() == null);

            for (Appartement a : form.getAppartements()) {

                System.out.println("ID APPART = " + a.getId());
                System.out.println("NUM = " + a.getNumAppart());
                System.out.println("LOYER = " + a.getLoyerMensuel());
            }
            
            //Toute la logique est dans le service
            service.saveImmeubleWithAppartement(form);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    isNew ? "Enregistrement réussi" : "Modification réussie"
            );

        } catch (SecurityException e) {
            // 🔒 sécurité SaaS
            redirectAttributes.addFlashAttribute("error", "Accès refusé");

        } catch (IllegalArgumentException e) {
            // ⚠️ erreurs métier (ex: bailleur manquant)
            redirectAttributes.addFlashAttribute("error", e.getMessage());

        } catch (Exception e) {
            // 💥 erreur inattendue
            redirectAttributes.addFlashAttribute("error", "Erreur inattendue");
            e.printStackTrace();
        }

        return "redirect:" + Routes.ROUTE_IMMEUB;
    }

    
    // SUPPRESSION
    @PreAuthorize("@auth.canDelete(T(com.app.security.Menus).PATRIMOINE)")
    @GetMapping("/delete/{id}")
    public String deleteImmeub(@PathVariable("id") Integer id, RedirectAttributes redirectAttrs) {
        service.delete(id);
        
        redirectAttrs.addFlashAttribute("successMessage", "Suppression effectuée avec succès !");
        
        return "redirect:" + Routes.ROUTE_IMMEUB;
    }
    
 
    @GetMapping(value = "/api/appartements", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Map<String, Object> searchAppartement(
	        @RequestParam String term,
	        @RequestParam(required = false) Integer currentId,
	        @RequestParam(required = false) Integer bailleurId,
	        @AuthenticationPrincipal UserPrincipal principal) {
	
	    if (term == null || term.trim().isEmpty()) {
	        return Map.of("results", List.of());
	    }
	
	    Integer agenceId = principal.getUtilisateur().getAgence().getId();
	
	    Page<Appartement> page =
	            appartementService.searchForAppartement(
	                    term,
	                    currentId,
	                    bailleurId,
	                    PageRequest.of(0, 50)
	            );
	
	    List<Map<String, Object>> results = page.getContent().stream()
	            .map(a -> {
	                Map<String, Object> m = new HashMap<>();
	                m.put("id", a.getId());
	                m.put("text",
	                        a.getLibelle() +" "+a.getNumAppart() + " (" + a.getLoyerMensuel() + " F CFA)"+" - Désignation: (" +
	                        a.getImmeuble().getNomImmeuble() + ") - Bailleur: (" +
	                        a.getImmeuble().getBailleur().getNom() + " - " +
	                        a.getImmeuble().getBailleur().getPrenom() + ") - Localisation: (" + a.getImmeuble().getAdresse()+" )"
	                        );
	                m.put("libelle", a.getLibelle());
	                m.put("loyerMensuel", a.getLoyerMensuel());
	                return m;
	            })
	            .toList();
	
	    return Map.of("results", results);
	}
    
    
    @GetMapping(value = "/api/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Page<ImmeubleDTO> search(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 8) Pageable pageable) {

        return service.searchDTO(keyword, pageable);
    }
    
    
}
