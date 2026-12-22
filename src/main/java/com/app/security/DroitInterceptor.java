package com.app.security;

import java.io.IOException;
import java.util.Comparator;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.app.entities.administration.Menu;
import com.app.repositories.administration.MenuRepository;
import com.app.service.administration.DroitService;
import com.app.service.administration.SecurityUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DroitInterceptor implements HandlerInterceptor {

    private final MenuRepository menuRepo;
    private final DroitService droits;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler)
            throws IOException {

        // Non connecté : Spring Security s'en occupe
        if (SecurityUtils.currentUser() == null) return true;

        String path = req.getRequestURI().substring(req.getContextPath().length());

        Optional<Menu> menu = menuRepo.findByActifTrueOrderByOrdre().stream()
                .filter(m -> m.getUrl() != null
                        && !"/".equals(m.getUrl())
                        && path.startsWith(m.getUrl()))
                .max(Comparator.comparingInt(m -> m.getUrl().length()));

        if (menu.isPresent() && !droits.can(menu.get().getCode(), "VIEW")) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé");
            return false;
        }
        return true;
    }
}