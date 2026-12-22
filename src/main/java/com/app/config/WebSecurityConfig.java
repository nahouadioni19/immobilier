package com.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.app.controller.common.Routes;
import com.app.security.CustomAuthenticationSuccessHandler;
import com.app.security.PasswordChangeFilter;
import com.app.service.security.CustomUserDetailsService;
import com.app.utils.Constants;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public WebSecurityConfig(CustomUserDetailsService customUserDetailsService,
                             PasswordEncoder passwordEncoder,
                             SessionRegistry sessionRegistry) {
        this.customUserDetailsService = customUserDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(DaoAuthenticationProvider authenticationProvider) {
        return new ProviderManager(authenticationProvider);
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            CustomAuthenticationSuccessHandler successHandler,
            PasswordChangeFilter passwordChangeFilter,
            DaoAuthenticationProvider authenticationProvider
    ) throws Exception {

        http
            .authenticationProvider(authenticationProvider)

            .authorizeHttpRequests(auth -> auth
            	    .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**",
            	                     "/fonts/**", "/favicon.ico").permitAll()
            	    .requestMatchers(Routes.ROUTE_LOGIN, Routes.ROUTE_ACCESS_DENIED,
            	                     Routes.ROUTE_LOGOUT, Routes.ROUTE_EXPIRED, "/expired").permitAll()

            	    .requestMatchers("/utilisateurs/change-password",
            	                     "/utilisateurs/change-password/**").authenticated()

            	    // Tableau de bord et suivi des loyers
            	    .requestMatchers("/").hasAuthority("MENU_ACCUEIL:VIEW")
            	    .requestMatchers("/dashboards/loyers-montant/**").hasAuthority("MENU_LOYERS_MONTANTS:VIEW")
            	    .requestMatchers("/dashboards/loyers/**").hasAuthority("MENU_LOYERS_PAIEMENTS:VIEW")

            	    // Recouvrement
            	    .requestMatchers("/recouvrements/a-encaisser/**").hasAuthority("MENU_RECOUV_A_ENCAISSER:VIEW")
            	    .requestMatchers("/recouvrements/encaissements/**").hasAuthority("MENU_RECOUV_ENCAISSEMENTS:VIEW")
            	    .requestMatchers("/recouvrements/recus-annuels/**").hasAuthority("MENU_RECOUV_RECUS_ANNUELS:VIEW")

            	    .requestMatchers("/encaissements/**").hasAuthority("MENU_ENCAISSEMENT:VIEW")
            	    .requestMatchers("/banques/**").hasAuthority("MENU_BANQUE:VIEW")
            	    .requestMatchers("/carnets/**").hasAuthority("MENU_CARNET:VIEW")

            	    // Bailleur
            	    .requestMatchers("/bailleurs/**").hasAuthority("MENU_BAILLEUR_ENROLEMENT:VIEW")
            	    .requestMatchers("/patrimoines/**").hasAuthority("MENU_PATRIMOINE:VIEW")

            	    // Maintenance
            	    .requestMatchers("/prestataires/**").hasAuthority("MENU_PRESTATAIRE:VIEW")
            	    .requestMatchers("/type-interventions/**").hasAuthority("MENU_TYPE_INTERVENTION:VIEW")
            	    .requestMatchers("/interventions/**").hasAuthority("MENU_INTERVENTION:VIEW")

            	    // Locataire
            	    .requestMatchers("/locataires/api/locataires").authenticated()
            	    .requestMatchers("/locataires/**").hasAuthority("MENU_LOCATAIRE_ENROLEMENT:VIEW")
            	    .requestMatchers("/bails/**").hasAuthority("MENU_BAIL:VIEW")

            	    // Référentiel
            	    .requestMatchers("/agences/**").hasAuthority("MENU_AGENCES:VIEW")
            	    .requestMatchers("/professions/**").hasAuthority("MENU_PROFESSION:VIEW")

            	 // Administration
            	    .requestMatchers("/roles/**").hasAuthority("MENU_ROLES:VIEW")
            	    .requestMatchers("/utilisateurs/**").hasAuthority("MENU_UTILISATEURS:VIEW")
            	    .requestMatchers("/administration/droits/**").hasAuthority("MENU_DROITS:VIEW")
            	    
            	 // Dans WebSecurityConfig, AVANT la règle "/locataires/**"
            	    /*.requestMatchers("/locataires/api/locataires")
            	        .hasAnyAuthority("MENU_REC_RECUS:VIEW", "MENU_LOCATAIRES:VIEW") */  // ADAPTER aux codes réels
            	    
            	    .anyRequest().authenticated()
            	)

            .formLogin(form -> form
                .loginPage(Routes.ROUTE_LOGIN)
                .loginProcessingUrl(Routes.ROUTE_LOGIN)
                .successHandler(successHandler)
                .failureUrl(Routes.ROUTE_LOGIN + "?error=true")
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl(Routes.ROUTE_LOGOUT)
                .logoutSuccessUrl(Routes.ROUTE_LOGIN + "?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID", Constants.COOKIES_NAME)
                .permitAll()
            )

            .addFilterAfter(passwordChangeFilter, UsernamePasswordAuthenticationFilter.class)

            .exceptionHandling(ex -> ex
                .accessDeniedHandler((request, response, exception) -> {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();

                    System.err.println("403 : " + request.getMethod() + " " + request.getRequestURI()
                            + " utilisateur=" + (auth != null ? auth.getName() : "ANONYME"));

                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé");
                })
            )

            .sessionManagement(session -> session
                .sessionFixation().migrateSession()
                .maximumSessions(Constants.MAX_SESSION)
                .sessionRegistry(sessionRegistry)
                .expiredUrl(Routes.ROUTE_EXPIRED)
            );

        return http.build();
    }
}