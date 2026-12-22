package com.app.controller.common;

import java.io.IOException;
import java.util.Comparator;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.app.entities.administration.Menu;
import com.app.repositories.administration.MenuRepository;
import com.app.service.administration.DroitService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DroitInterceptorAncien implements HandlerInterceptor {

    private final MenuRepository menuRepo;
    private final DroitService droits;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object h) throws IOException {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        Optional<Menu> menu = menuRepo.findByActifTrueOrderByOrdreAsc().stream()
                .filter(m -> m.getUrl() != null && path.startsWith(m.getUrl()) && !"/".equals(m.getUrl()))
                .max(Comparator.comparingInt(m -> m.getUrl().length()));   // préfixe le plus long
        if (menu.isPresent() && !droits.can(menu.get().getCode(), "VOIR")) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }
}