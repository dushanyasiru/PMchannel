package com.dc.tracker.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())                 // stateless JWT API, no CSRF cookie
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // TEMP-NO-LOGIN: everything open; JwtAuthFilter signs every request in as admin. Restore the block below to re-enable login.
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            /* ORIGINAL:
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login").permitAll()
                // user management and the systems list: super user only (must come before the general rules)
                .requestMatchers("/api/users/**", "/api/systems/**").hasRole(Role.SUPER_USER.name())
                // any logged-in user can read
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                // other changes need a login; the controllers then check who owns the record
                .requestMatchers("/api/**").authenticated()
                // the React app + its assets
                .anyRequest().permitAll())
            */
            .exceptionHandling(ex -> ex
                // 401 when there is no valid token, 403 when a viewer tries to change data
                .authenticationEntryPoint((request, response, authEx) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not logged in"))
                .accessDeniedHandler((request, response, deniedEx) ->
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "You do not have permission to do that")))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .httpBasic(h -> h.disable())
            .formLogin(f -> f.disable());
        return http.build();
    }

    // static: UserStore (needed by the JWT filter, which this class needs) also uses the encoder
    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
