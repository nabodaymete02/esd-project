package com.esd.erp.config;

import com.esd.erp.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UserService userService,
                                           JwtDecoder jwtDecoder) throws Exception {
        http
                // Bearer token in the Authorization header: no cookies, no server session,
                // so there is nothing for CSRF to attack
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/admin/**").hasRole(UserService.ADMIN)
                        .requestMatchers("/api/registrations/**").hasRole(UserService.STUDENT)
                        .requestMatchers("/api/courses/**").hasAnyRole(UserService.ADMIN, UserService.STUDENT)
                        // sign-in: the Google token is checked in AuthController, there is no login yet.
                        // refresh and logout are public too: the access token may already have expired,
                        // they are protected by the refresh token cookie instead
                        .requestMatchers("/api/auth/google", "/api/auth/refresh", "/api/auth/logout").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                // Every other API call is authenticated by our own JWT.
                // The role is looked up in the database on each call, never taken from the token.
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(token -> {
                                    String email = token.getClaimAsString("email");
                                    List<SimpleGrantedAuthority> roles = userService.findRole(email)
                                            .map(r -> List.of(new SimpleGrantedAuthority("ROLE_" + r)))
                                            .orElse(List.of());
                                    return new JwtAuthenticationToken(token, roles, email);
                                })))
                // API calls without a login get 401
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        request -> request.getRequestURI().startsWith("/api/")));
        return http.build();
    }
}
