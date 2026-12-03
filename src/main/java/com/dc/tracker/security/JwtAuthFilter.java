package com.dc.tracker.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.dc.tracker.model.AppUser;
import com.dc.tracker.store.UserStore;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Runs on every request: if there's a valid "Authorization: Bearer <token>"
 * header, it marks the request as authenticated.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserStore users;

    public JwtAuthFilter(JwtService jwtService, UserStore users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // TEMP-NO-LOGIN: treat every request as the super user "admin". Remove this block (and the early return) to restore login.
        AuthUser tempAdmin = new AuthUser("admin", Role.SUPER_USER);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                tempAdmin, null, List.of(new SimpleGrantedAuthority("ROLE_" + Role.SUPER_USER.name()))));
        if (true) {
            chain.doFilter(request, response);
            return;
        }
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                AuthUser tokenUser = jwtService.parse(header.substring(7));
                // role and active flag come from the user list, so a change by the super user applies at once
                AppUser current = users.find(tokenUser.username()).filter(AppUser::active).orElseThrow();
                AuthUser user = new AuthUser(current.username(), current.role());
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()));
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception ignored) {
                // Invalid or expired token -> request stays unauthenticated.
            }
        }
        chain.doFilter(request, response);
    }
}
