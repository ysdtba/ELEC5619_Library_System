package com.example.library.config;

/*
    • Define which paths are open, which require login, and which require specific roles.
    • Define exception semantics (401 vs 403), session policy (stateless), and CORS whitelist.
    • Add the JwtAuthFilter in the correct position (before UsernamePasswordAuthenticationFilter).
    • CORS: cross origin resource sharing, a security system
*/
import com.example.library.security.JwtAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                // close csrf
                .csrf(csrf -> csrf.disable())
                // enable CORS using bean below (if present)
                .cors(cors -> {})
                // Session management: Stateless, using JWT carried in each request
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Configure request-based authentication rules (role permissions)
                .authorizeHttpRequests(auth -> auth
                        // allow error to public or spring security will hold up error causing loop or 403
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // auth
                        .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/logout").authenticated()

                        // docs
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()

                        // ===== Ratings =====
                        // ratings: summary is public
                        .requestMatchers(HttpMethod.GET, "/api/books/*/rating/summary").permitAll()

                        // ratings: user-specific paths require login
                        .requestMatchers(HttpMethod.GET, "/api/books/*/rating").hasAnyRole("READER","LIBRARIAN")
                        .requestMatchers(HttpMethod.POST, "/api/books/*/rating").hasAnyRole("READER","LIBRARIAN")
                        .requestMatchers(HttpMethod.DELETE, "/api/books/*/rating").hasAnyRole("READER","LIBRARIAN")

                        // ===== Books =====
                        // public reads
                        .requestMatchers(HttpMethod.GET, "/api/books/**").permitAll()
                        // librarian writes only
                        .requestMatchers(HttpMethod.POST, "/api/books").hasRole("LIBRARIAN")
                        .requestMatchers(HttpMethod.DELETE, "/api/books/**").hasRole("LIBRARIAN")
                        // borrowing: any authenticated Reader/Librarian
                        .requestMatchers(HttpMethod.POST, "/api/books/*/borrow").hasAnyRole("READER","LIBRARIAN")
                        // FIX: return path must match controller: /api/books/{bookid}/return
                        .requestMatchers(HttpMethod.POST, "/api/books/*/return").hasAnyRole("READER","LIBRARIAN")

                        // ===== Reviews =====
                        // create = any authenticated user
                        .requestMatchers(HttpMethod.POST, "/api/books/*/reviews").hasAnyRole("READER","LIBRARIAN")
                        // moderation = Librarian only
                        .requestMatchers(HttpMethod.PUT, "/api/reviews/*/moderation").hasRole("LIBRARIAN")
                        // delete = Librarian only (admin path)
                        .requestMatchers(HttpMethod.DELETE, "/api/admin/reviews/**").hasRole("LIBRARIAN")

                        // ====== Notification ======
                        .requestMatchers(HttpMethod.GET, "/api/notifications").hasAnyRole("READER","LIBRARIAN")
                        .requestMatchers(HttpMethod.PATCH, "/api/notifications/**").hasAnyRole("READER","LIBRARIAN")

                        // ===== Everything else =====
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        // haven't authenticated, return 401 not return to login page
                        .authenticationEntryPoint((req, res, e) -> res.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                        // disable access, return 403 forbidden
                        .accessDeniedHandler((req, res, e) -> res.sendError(HttpServletResponse.SC_FORBIDDEN))
                )
                // customize the JWT filter, analyse token then build securityContext
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build(); // build and return filter
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        // create CORS
        var cfg = new CorsConfiguration();
        // allow two local frontend host
        cfg.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        // allowed HTTP methods
        cfg.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        // only authorization can hold bearer token
        cfg.setAllowedHeaders(List.of("Authorization","Content-Type","Accept"));
        // allow hold cookie, authorization header
        cfg.setAllowCredentials(true);

        // register CORS
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
