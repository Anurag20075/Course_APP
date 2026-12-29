package com.course_app.Course_App.Filter;

import java.io.IOException;

import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.course_app.Course_App.Service.MyUserDetailsService;
import com.course_app.Course_App.utils.JwtUtils;
import com.course_app.Course_App.account.AccountPrincipal;

import io.jsonwebtoken.JwtException;
import com.course_app.Course_App.Config.SecurityErrors;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final MyUserDetailsService userDetailsService;
    private final SecurityErrors errors;

    public JwtAuthFilter(JwtUtils jwtUtils, MyUserDetailsService userDetailsService, SecurityErrors errors) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (authHeader != null && (authHeader.length() > 8192 || authHeader.contains(",")
                || java.util.Collections.list(request.getHeaders("Authorization")).size() != 1)) {
            errors.write(response, 401, "Invalid or expired token");
            return;
        }
        if (authHeader == null || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwtToken = authHeader.substring(7);
        try {
            var identity = jwtUtils.verify(jwtToken);
            String userName = identity.subject();
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails user = userDetailsService.loadUserByUsername(userName);
                if (!(user instanceof AccountPrincipal account) || !account.isEnabled()
                        || identity.tokenVersion() != account.tokenVersion() || !userName.equals(user.getUsername())) {
                    throw new JwtException("Invalid subject");
                }
                account.eraseCredentials();
                var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (org.springframework.dao.DataAccessException e) {
            SecurityContextHolder.clearContext();
            errors.write(response, 503, "Authentication temporarily unavailable");
            return;
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            SecurityContextHolder.clearContext();
            errors.write(response, 401, "Invalid or expired token");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
