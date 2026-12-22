package com.app.security;

import java.util.List;

public record MenuItem(String code, String libelle, String icone, String url, List<MenuItem> enfants) {

    public boolean isActive(String uri) {
        if (uri == null || url == null) return false;
        if ("/".equals(url)) return "/".equals(uri);
        return uri.startsWith(url);
    }

    public boolean isOpen(String uri) {
        return enfants.stream().anyMatch(c -> c.isActive(uri));
    }
}