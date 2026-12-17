package id.perumdamts.kepegawaian.config.security;

import id.perumdamts.kepegawaian.dto.appwrite.AppwriteUser;
import id.perumdamts.kepegawaian.dto.appwrite.Prefs;
import id.perumdamts.kepegawaian.enums.AppPermission;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Component
@Profile("development")
public class DevAuthFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";
    private static final String AUTHORIZATION = "Authorization";

    // Override Permission untuk uji 403 di dev:
    // - kosong / tidak di-set -> semua Permission dari enum AppPermission
    // - daftar dipisah koma   -> hanya Permission yang disebut (format ENTITY:ACTION)
    // - "none"                -> tanpa Permission
    @Value("${security.dev.permissions:}")
    private String devPermissions;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Ada Bearer token: biarkan JwtAuthFilter yang memutuskan
        // (valid -> user asli, invalid -> 401 strict). Jangan inject, jangan clear.
        if (hasBearerToken(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Prefs prefs = new Prefs();
            prefs.setRoles(Set.of());

            AppwriteUser devUser = new AppwriteUser(
                    null, null, Boolean.FALSE, null, null,
                    null, Boolean.FALSE, Boolean.FALSE, prefs
            );
            devUser.set$id("DEV");

            List<SimpleGrantedAuthority> authorities = new ArrayList<>(devUser.getAuthorities());
            authorities.addAll(resolvePermissions());

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(devUser, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(auth);

            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    List<SimpleGrantedAuthority> resolvePermissions() {
        String raw = devPermissions == null ? "" : devPermissions.trim();
        if (raw.isEmpty()) {
            return allPermissions();
        }
        if ("none".equalsIgnoreCase(raw)) {
            return List.of();
        }
        Set<String> known = Set.copyOf(Arrays.stream(AppPermission.values())
                .map(AppPermission::getAuthority)
                .toList());
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(known::contains)
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private List<SimpleGrantedAuthority> allPermissions() {
        return Arrays.stream(AppPermission.values())
                .map(AppPermission::getAuthority)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private boolean hasBearerToken(HttpServletRequest request) {
        String header = request.getHeader(AUTHORIZATION);
        return header != null
                && header.startsWith(BEARER)
                && !header.substring(BEARER.length()).isBlank();
    }
}
