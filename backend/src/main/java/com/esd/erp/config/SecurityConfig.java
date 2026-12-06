package com.esd.erp.config;

import com.esd.erp.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class SecurityConfig {

    private static final String TOKEN_COOKIE = "ERP_TOKEN";
    private static final Duration TOKEN_VALIDITY = Duration.ofHours(1);

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UserService userService,
                                           JwtEncoder jwtEncoder, JwtDecoder jwtDecoder,
                                           @Value("${app.url}") String appUrl) throws Exception {
        OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService = oidcUserService(userService);

        http
                // the token is in a cookie, so state changing requests need a CSRF token.
                // It is kept in the XSRF-TOKEN cookie and React sends it back in a header.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/admin/**").hasRole(UserService.ADMIN)
                        .requestMatchers("/api/registrations/**").hasRole(UserService.STUDENT)
                        .requestMatchers("/api/courses/**").hasAnyRole(UserService.ADMIN, UserService.STUDENT)
                        .requestMatchers("/api/logout", "/oauth2/**", "/login/oauth2/**").permitAll()
                        .anyRequest().authenticated())
                // Authorization code flow with Google: the backend redirects to Google, Google calls
                // back with a code, and the backend exchanges it using the client secret.
                .oauth2Login(oauth -> oauth
                        .userInfoEndpoint(info -> info.oidcUserService(oidcUserService))
                        .successHandler((request, response, authentication) -> {
                            // the session was only needed for the Google handshake
                            request.getSession().invalidate();
                            SecurityContextHolder.clearContext();
                            if (authentication.getAuthorities().isEmpty()) {
                                // Google account is valid but not registered in the ERP
                                response.sendRedirect(appUrl + "/?loginError=invalid");
                                return;
                            }
                            OidcUser user = (OidcUser) authentication.getPrincipal();
                            response.addHeader(HttpHeaders.SET_COOKIE,
                                    tokenCookie(jwtEncoder, user.getEmail()).toString());
                            response.sendRedirect(appUrl + "/");
                        })
                        .failureHandler((request, response, exception) ->
                                response.sendRedirect(appUrl + "/?loginError=failed")))
                // From now on every API call is authenticated by our own JWT cookie
                .oauth2ResourceServer(rs -> rs
                        .bearerTokenResolver(SecurityConfig::tokenFromCookie)
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(token -> {
                                    String email = token.getClaimAsString("email");
                                    List<SimpleGrantedAuthority> roles = userService.findRole(email)
                                            .map(r -> List.of(new SimpleGrantedAuthority("ROLE_" + r)))
                                            .orElse(List.of());
                                    return new JwtAuthenticationToken(token, roles, email);
                                })))
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .deleteCookies(TOKEN_COOKIE)
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_OK)))
                // API calls without a login get 401 instead of a redirect to Google
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        request -> request.getRequestURI().startsWith("/api/")));
        return http.build();
    }

    // Our own token: subject and email are the Google e-mail, valid for one hour.
    // HttpOnly, so JavaScript in the page cannot read it.
    private static ResponseCookie tokenCookie(JwtEncoder encoder, String email) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(email)
                .claim("email", email)
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_VALIDITY))
                .build();
        String token = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return ResponseCookie.from(TOKEN_COOKIE, token)
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(TOKEN_VALIDITY)
                .build();
    }

    // Reads the token from the cookie, only for /api calls
    private static String tokenFromCookie(HttpServletRequest request) {
        if (!request.getRequestURI().startsWith("/api/") || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (TOKEN_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    // Loads the Google user after the code exchange and gives it the ERP role.
    // A Google account without a verified e-mail, or not in the ERP, gets no role.
    private OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(UserService userService) {
        OidcUserService google = new OidcUserService();
        return request -> {
            OidcUser user = google.loadUser(request);
            List<GrantedAuthority> roles = new ArrayList<>();
            if (Boolean.TRUE.equals(user.getEmailVerified())) {
                userService.findRole(user.getEmail())
                        .ifPresent(role -> roles.add(new SimpleGrantedAuthority("ROLE_" + role)));
            }
            return new DefaultOidcUser(roles, user.getIdToken(), user.getUserInfo());
        };
    }

    // Makes sure the XSRF-TOKEN cookie is sent to the browser on every response
    private static class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                        FilterChain chain) throws ServletException, IOException {
            CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                token.getToken();
            }
            chain.doFilter(request, response);
        }
    }
}