package com.app.controller.recouvre;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.app.security.UserPrincipal; // à adapter selon le package où tu as défini UserPrincipal

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import com.app.service.recouvre.ContratBailService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.app.controller.common.Routes;
import com.app.dto.BailDTO;
import com.app.dto.revision.RevisionLoyerDto;
import com.app.entities.recouvre.Appartement;
import com.app.entities.recouvre.Bail;
import com.app.entities.recouvre.Locataire;
import com.app.repositories.BailSelectProjection;
import com.app.service.recouvre.AppartementService;
import com.app.service.recouvre.BailService;
import com.app.service.recouvre.ContratBailService;
import com.app.service.recouvre.LocataireService;

//Imports : org.springframework.format.annotation.DateTimeFormat,
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
@RequestMapping(Routes.ROUTE_BAIL)
public class BailController {

    private final BailService service;
    private final LocataireService locataireService;
    private final AppartementService appartementService;
    
    // 1) Champ + constructeur : ajouter ContratBailService
	 private final ContratBailService contratBailService;
    
    private static final Logger LOG = LoggerFactory.getLogger(BailController.class); // adaptez le nom de la classe

    
    @Autowired
	private MessageSource messageSource;
    
    public BailController(BailService service, 
    			LocataireService locataireService, AppartementService appartementService, 
    			ContratBailService contratBailService) {
        this.service = service;
        this.locataireService = locataireService;
        this.appartementService = appartementService;
        this.contratBailService = contratBailService;
    }
    
    // Liste initiale + pagination
    @PreAuthorize("@auth.canView(T(com.app.security.Menus).BAIL)")
    @GetMapping
    public String listBails(
            Model model,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        Page<BailDTO> bailsPage = service.search("", pageable);

        model.addAttribute("bailsPage", bailsPage);

        return "locataire/bail/list";
    }
    
    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).BAIL)")
    @GetMapping("/create")
    public String showBailForm(Model model) {
        Bail bail = new Bail();
        bail.setLocataire(new Locataire()); // 🔥 important
        bail.setAppartement(new Appartement());

        model.addAttribute("bail", bail);
        return "locataire/bail/form";
    }
    

    @PreAuthorize("@auth.canCreate(T(com.app.security.Menus).BAIL) or @auth.canEdit(T(com.app.security.Menus).BAIL)")
    @PostMapping("/save")
    public String saveBail(
            @ModelAttribute Bail bail,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        boolean isNew = (bail.getId() == null);

        try {
            // 🔹 Validation côté serveur
            if (bail.getLocataire() == null || bail.getLocataire().getId() == null) {
                throw new RuntimeException("Veuillez sélectionner un locataire");
            }

            if (bail.getAppartement() == null || bail.getAppartement().getId() == null) {
                throw new RuntimeException("Veuillez sélectionner un appartement");
            }

            // 🔹 Récupérer les entités complètes à partir des IDs
            bail.setLocataire(
                locataireService.findById(bail.getLocataire().getId())
                    .orElseThrow(() -> new RuntimeException("Locataire introuvable"))
            );

            bail.setAppartement(
                appartementService.findById(bail.getAppartement().getId())
                    .orElseThrow(() -> new RuntimeException("Appartement introuvable"))
            );

            // 👉 Laisser le service gérer la logique métier
            if (isNew) {
                service.creerBail(bail);
            } else {
                service.modifierBail(bail);
            }

            // 🔹 Message succès i18n
            String successMessage = messageSource.getMessage(
                    isNew ? "success.enregistrement" : "success.modification",
                    null,
                    LocaleContextHolder.getLocale()
            );
            redirectAttributes.addFlashAttribute("successMessage", successMessage);

            return "redirect:" + Routes.ROUTE_BAIL;

        } catch (Exception e) {
            // 🔹 Préparer le formulaire avec les données actuelles et message d'erreur
            model.addAttribute("bail", bail);
            model.addAttribute("errorMessage", e.getMessage());

            // 🔹 Injecter currentLocataire/currentAppartement pour Select2
            if (bail.getLocataire() != null && bail.getLocataire().getId() != null) {
                model.addAttribute("currentLocataire",
                        locataireService.findById(bail.getLocataire().getId()).orElse(null));
            }

            if (bail.getAppartement() != null && bail.getAppartement().getId() != null) {
                model.addAttribute("currentAppartement",
                        appartementService.findById(bail.getAppartement().getId()).orElse(null));
            }

            return "locataire/bail/form";
        }
    }
    
    @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).BAIL)")
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") int id, Model model) {

        // 🔹 Charger le bail avec le locataire et l'appartement courant (JOIN FETCH)
        Bail bail = service.findByIdWithLocataireAndAppartement(id)
            .orElseThrow(() -> new IllegalArgumentException("Bail introuvable : " + id));

        // ⚡ Préparer le bail dans le modèle
        model.addAttribute("bail", bail);

        // 🔹 Préparer les options pour le select (uniquement l’élément courant)
        if (bail.getLocataire() != null) {
            model.addAttribute("currentLocataire", bail.getLocataire());
        }
        if (bail.getAppartement() != null) {
            model.addAttribute("currentAppartement", bail.getAppartement());
        }

        return "locataire/bail/form";
    }

    // SUPPRESSION
    @PreAuthorize("@auth.canDelete(T(com.app.security.Menus).BAIL)")
    @GetMapping("/delete/{id}")
    public String deleteBail(@PathVariable("id") int id, RedirectAttributes redirectAttrs) {
        service.delete(id);
        
        redirectAttrs.addFlashAttribute("successMessage", "Suppression effectuée avec succès !");
        
        return "redirect:" + Routes.ROUTE_BAIL;
    }
     
    @PreAuthorize("@auth.canValidate(T(com.app.security.Menus).BAIL)")
    @PostMapping("/valideresilier/{id}")
    public String resilierBail(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes
    ) {

        service.resilier(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Bail résilié avec succès");

        return "redirect:" + Routes.ROUTE_BAIL;
    }
    
    @PreAuthorize("@auth.canValidate(T(com.app.security.Menus).BAIL)")
    @GetMapping("/resilier/{id}")
    public String showResilier(@PathVariable("id") int id, Model model) {

        // 🔹 Charger le bail avec le locataire et l'appartement courant (JOIN FETCH)
        Bail bail = service.findByIdWithLocataireAndAppartement(id)
            .orElseThrow(() -> new IllegalArgumentException("Bail introuvable : " + id));

        // ⚡ Préparer le bail dans le modèle
        model.addAttribute("bail", bail);

        // 🔹 Préparer les options pour le select (uniquement l’élément courant)
        if (bail.getLocataire() != null) {
            model.addAttribute("currentLocataire", bail.getLocataire());
        }
        if (bail.getAppartement() != null) {
            model.addAttribute("currentAppartement", bail.getAppartement());
        }
        
        model.addAttribute("readOnly", true);

        return "locataire/bail/detail";
    }
    
    
    
    @GetMapping(value = "/api/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Page<BailDTO> search(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 8) Pageable pageable) {

        return service.search(keyword, pageable);
    }
    
 // ============================================================
 // REVISION DU LOYER
 // ============================================================

 /**
  * Afficher le formulaire de révision du loyer.
  */
     @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).BAIL)")
	 @GetMapping("/{id}/revision-loyer")
	 public String afficherFormulaireRevisionLoyer(
	         @PathVariable("id") int id,
	         Model model,
	         RedirectAttributes redirectAttributes) {
	
	     Bail bail = service.findByIdWithLocataireAndAppartement(id)
	             .orElseThrow(() ->
	                     new IllegalArgumentException("Bail introuvable : " + id));
	
	     // Une révision est autorisée uniquement sur un bail actif.
	     if (bail.getStatut() != com.app.enums.StatutBail.ACTIF) {
	         redirectAttributes.addFlashAttribute(
	                 "errorMessage",
	                 "La révision du loyer est réservée aux baux actifs.");
	
	         return "redirect:" + Routes.ROUTE_BAIL;
	     }
	
	     model.addAttribute("bail", bail);
	     model.addAttribute("nouveauMontantLoyer", bail.getMontantLoyer());
	     model.addAttribute(
	             "dateEffetLoyer",
	             bail.getDateEffetLoyer() != null
	                     ? bail.getDateEffetLoyer()
	                     : LocalDate.now());
	
	     return "locataire/bail/revision-loyer";
	 }


 /**
  * Enregistrer la révision du loyer.
  */
	 
     @PreAuthorize("@auth.canEdit(T(com.app.security.Menus).BAIL)")
	 @PostMapping("/{id}/revision-loyer")
	 public String enregistrerRevisionLoyer(
	         @PathVariable("id") int id,
	         @RequestParam("nouveauMontantLoyer") Long nouveauMontantLoyer,
	         @RequestParam("dateEffetLoyer")
	         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEffetLoyer,
	         RedirectAttributes redirectAttributes) {

	     try {
	         service.reviserLoyer(id, nouveauMontantLoyer, dateEffetLoyer);

	         redirectAttributes.addFlashAttribute(
	                 "successMessage",
	                 "Révision du loyer enregistrée avec succès.");

	         return "redirect:" + Routes.ROUTE_BAIL;

	     } catch (IllegalArgumentException | IllegalStateException
	              | AccessDeniedException e) {

	         redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());

	     } catch (Exception e) {

	         LOG.error("Échec de la révision du loyer du bail {}", id, e);
	         redirectAttributes.addFlashAttribute(
	                 "errorMessage",
	                 "Impossible d'enregistrer la révision du loyer.");
	     }

	     // En cas d'erreur : retour sur le formulaire, saisie conservée.
	     // Le GET de cette page ne doit pas écraser ces deux attributs :
	     //   if (!model.containsAttribute("nouveauMontantLoyer")) { ... }
	     redirectAttributes.addFlashAttribute("nouveauMontantLoyer", nouveauMontantLoyer);
	     redirectAttributes.addFlashAttribute("dateEffetLoyer", dateEffetLoyer);

	     return "redirect:" + Routes.ROUTE_BAIL + "/" + id + "/revision-loyer";
	 }

    
    @GetMapping("/bail/{bailId}/arretes")
    @ResponseBody
    public Map<String, Object> getBailArretes(@PathVariable Integer bailId) {
        Bail bail = service.findById(bailId)
                .orElseThrow(() -> new RuntimeException("Bail introuvable"));

        Map<String, Object> result = new HashMap<>();
        
        LocalDate debut = bail.getDateDebut(); // 05-12-2025
        LocalDate today = LocalDate.now();
        
        long monthsArrieres = 0;
        if (today.isAfter(debut)) {
            monthsArrieres = ChronoUnit.MONTHS.between(
                debut.withDayOfMonth(1), today.withDayOfMonth(1)
            );
        }

        Long loyerMensuel = bail.getMontantLoyer();
        Long totalArriere = monthsArrieres * loyerMensuel;

        result.put("loyer", loyerMensuel);
        result.put("monthsArrieres", monthsArrieres);
        result.put("totalArriere", totalArriere);

        return result;
    }
     
    @GetMapping(value = "/api/bails", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<BailSelectProjection> getBails(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer id) {

        return service.findBailDetailsNative(principal, agentId, keyword, id);
    }
    
    
    @GetMapping(value = "/api/bails/{id}/revisions", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<RevisionLoyerDto> getRevisions(@PathVariable Integer id) {
        return service.findRevisionsByBail(id);
    }
    
    
 // ===== À AJOUTER dans BailController =====

 // Imports à ajouter :
 // import org.springframework.http.ContentDisposition;
 // import org.springframework.http.HttpHeaders;
 // import org.springframework.http.ResponseEntity;
 // import com.app.service.recouvre.ContratBailService;


	 // 2) Endpoint : GET {ROUTE_BAIL}/{id}/contrat  (?download=true pour télécharger)
     @PreAuthorize("@auth.canPrint(T(com.app.security.Menus).BAIL)")
	 @GetMapping("/{id}/contrat")
	 @ResponseBody
	 public ResponseEntity<byte[]> contratPdf(
	         @PathVariable("id") Integer id,
	         @RequestParam(defaultValue = "false") boolean download) {
	
	     byte[] pdf = contratBailService.genererPdf(id);
	
	     ContentDisposition cd = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
	             .filename("contrat-bail-" + id + ".pdf")
	             .build();
	
	     return ResponseEntity.ok()
	             .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
	             .contentType(MediaType.APPLICATION_PDF)
	             .body(pdf);
	 }
    
}

