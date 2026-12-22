package com.app.security;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class LandingPageResolver {

    // { droit requis, page d'arrivée } dans l'ordre de priorité
    private static final List<String[]> CIBLES = List.of(
        new String[] {"MENU_ACCUEIL:VIEW",             "/"},
        new String[] {"MENU_LOYERS_MONTANTS:VIEW",     "/dashboards/loyers-montant"},
        new String[] {"MENU_LOYERS_PAIEMENTS:VIEW",    "/dashboards/loyers"},
        new String[] {"MENU_RECOUV_A_ENCAISSER:VIEW",  "/recouvrements/a-encaisser"},
        new String[] {"MENU_RECOUV_ENCAISSEMENTS:VIEW","/recouvrements/encaissements"},
        new String[] {"MENU_RECOUV_RECUS_ANNUELS:VIEW","/recouvrements/recus-annuels"},
        new String[] {"MENU_ENCAISSEMENT:VIEW",        "/encaissements"},
        new String[] {"MENU_BANQUE:VIEW",              "/banques"},
        new String[] {"MENU_CARNET:VIEW",              "/carnets"},
        new String[] {"MENU_BAILLEUR_ENROLEMENT:VIEW", "/bailleurs"},
        new String[] {"MENU_PATRIMOINE:VIEW",          "/patrimoines"},
        new String[] {"MENU_LOCATAIRE_ENROLEMENT:VIEW","/locataires"},
        new String[] {"MENU_BAIL:VIEW",                "/bails"},
        new String[] {"MENU_PRESTATAIRE:VIEW",         "/prestataires"},
        new String[] {"MENU_TYPE_INTERVENTION:VIEW",   "/type-interventions"},
        new String[] {"MENU_INTERVENTION:VIEW",        "/interventions"},
        new String[] {"MENU_AGENCES:VIEW",             "/agences"},
        new String[] {"MENU_PROFESSION:VIEW",          "/professions"},
        new String[] {"MENU_ROLES:VIEW",               "/roles"},
        new String[] {"MENU_UTILISATEURS:VIEW",        "/utilisateurs"},
        new String[] {"MENU_DROITS:VIEW",              "/administration/droits"}
    );

    /** Retourne le chemin (sans context path) de la première page autorisée, ou null. */
    public String resolve(Authentication auth) {
        if (auth == null) return null;

        var droits = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());

        for (String[] c : CIBLES) {
            if (droits.contains(c[0])) {
                return c[1];
            }
        }
        return null;
    }
}