package com.example.library.security;

import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@Component
// define a new JWT filter, before request transfer to controller would analyse JWT at first
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,  // HTTP request
            @NonNull HttpServletResponse response, // HTTP response
            @NonNull FilterChain chain  // filter chain
    ) throws ServletException, IOException {

        // case1: Allow CORS preflight to pass through
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        // case2: If already authenticated (e.g., another filter), skip
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }
        // case3: get authorization from request head
        String header = request.getHeader("Authorization");
        // must start with Bearer
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            try {
                // check JWT, get the email
                String subject = jwtService.validateAndGetSubject(token); // email in sub
                // look up DB by email to check if user exists
                userRepository.findByEmail(subject).ifPresent(user -> {
                    // Optional: block banned/pending users
                    if (user.getStatus() != User.Status.active) {
                        return; // don’t authenticate non-active accounts
                    }

                    // rebuild the role: add prefix ROLE_ as spring security request
                    String roleName = "ROLE_" + user.getRole().name().toUpperCase();
                    // construct new user
                    var auth = new UsernamePasswordAuthenticationToken(
                            subject,
                            null,
                            List.of(new SimpleGrantedAuthority(roleName))
                    );

                    // extra information such as IP address
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    // put the user into context, so system can check its role
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });

            } catch (Exception ex) {
            }
        }
        // call the filter chain again
        chain.doFilter(request, response);
    }
}