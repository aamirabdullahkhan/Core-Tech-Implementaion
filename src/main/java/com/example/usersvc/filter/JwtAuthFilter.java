package com.example.usersvc.filter;

import com.example.usersvc.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private JwtUtil jwtUtil;
    private UserDetailsService userDetailsService;

    public JwtAuthFilter(JwtUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        log.info("JWT Filter processing request to: {}", request.getRequestURI());

        try {
            String header = request.getHeader("Authorization");
            String jwt = null;

            if (header != null && header.startsWith("Bearer ")) {
                jwt = header.substring(7);
                log.info("JWT token found in Authorization header");
            } else {
                log.debug("No JWT token found in Authorization header");
            }

            if (jwt != null) {
                String username = jwtUtil.extractUsername(jwt);
                log.debug("Extracted username from JWT: {}", username);

                if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                    log.debug("Loaded UserDetails for username: {}", username);

                    if (jwtUtil.validateToken(jwt, userDetails)) {
                        log.info("JWT token validated successfully for user: {}", username);

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails,
                                        null,
                                        userDetails.getAuthorities()
                                );

                        authentication.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request)
                        );

                        SecurityContextHolder.getContext().setAuthentication(authentication);
                        log.info("Authentication set in SecurityContext for user: {}", username);

                    } else {
                        log.warn("JWT token validation failed for user: {}", username);
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error processing JWT token: {}", e.getMessage(), e);
        }

        chain.doFilter(request, response);
    }
}

