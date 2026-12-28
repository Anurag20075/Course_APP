package com.course_app.Course_App.Config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.LinkedHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public final class AuthRateLimitFilter extends OncePerRequestFilter {
    private static final int MAX_CLIENTS = 10_000;
    private static final RequestMatcher LOGIN = PathPatternRequestMatcher.withDefaults()
            .matcher(HttpMethod.POST, "/auth/login");
    private static final RequestMatcher REGISTER = PathPatternRequestMatcher.withDefaults()
            .matcher(HttpMethod.POST, "/auth/register");

    private record Key(String address, boolean login) {}
    private record Window(long expires, int used) {}

    private final LinkedHashMap<Key, Window> windows = new LinkedHashMap<>();
    private final SecurityErrors errors;
    private final Clock clock;
    private final int loginLimit;
    private final int registerLimit;

    @Autowired
    public AuthRateLimitFilter(SecurityErrors errors, @Value("${app.auth.login-limit}") int loginLimit,
                               @Value("${app.auth.register-limit}") int registerLimit) {
        this(errors, loginLimit, registerLimit, Clock.systemUTC());
    }

    AuthRateLimitFilter(SecurityErrors errors, int loginLimit, int registerLimit, Clock clock) {
        if (loginLimit < 1 || registerLimit < 1) throw new IllegalArgumentException("Invalid authentication limits");
        this.errors = errors;
        this.clock = clock;
        this.loginLimit = loginLimit;
        this.registerLimit = registerLimit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        boolean login = LOGIN.matches(request);
        if (login || REGISTER.matches(request)) {
            long retry = reserve(new Key(request.getRemoteAddr(), login), login ? loginLimit : registerLimit);
            if (retry > 0) {
                response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retry));
                errors.write(response, 429, "Too many requests");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    // Insertion order is expiry order. Only admission is synchronized, never BCrypt or database work.
    private synchronized long reserve(Key key, int limit) {
        long now = clock.instant().getEpochSecond();
        while (!windows.isEmpty() && windows.firstEntry().getValue().expires() <= now) {
            windows.pollFirstEntry();
        }
        Window window = windows.get(key);
        if (window == null) {
            if (windows.size() == MAX_CLIENTS) return windows.firstEntry().getValue().expires() - now;
            window = new Window(now + 60, 0);
        }
        if (window.used() >= limit) return window.expires() - now;
        windows.put(key, new Window(window.expires(), window.used() + 1));
        return 0;
    }
}
