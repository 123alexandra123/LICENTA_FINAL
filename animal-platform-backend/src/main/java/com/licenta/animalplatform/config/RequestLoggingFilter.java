package com.licenta.animalplatform.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * înregistrează informațiile esențiale despre cererile HTTP, fără a păstra date sensibile în loguri
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    /**
     * urmărește o cerere HTTP de la intrare până la răspuns și notează în log cât a durat și ce status a primit
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long startedAt = System.currentTimeMillis();

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (shouldLog(request)) {
                String method = request.getMethod();
                String path = sanitizePath(request.getRequestURI());
                int status = response.getStatus();
                long duration = System.currentTimeMillis() - startedAt;

                if (status >= 400) {
                    log.warn("{} {} -> {} ({} ms)", method, path, status, duration);
                } else {
                    log.info("{} {} -> {} ({} ms)", method, path, status, duration);
                }
            }
        }
    }

    /**
     * decide dacă cererea merită păstrată în log, evitând zgomotul produs de citirile obișnuite
     */
    private boolean shouldLog(HttpServletRequest request) {
        String method = request.getMethod();
        return (!"GET".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method))
                || request.getRequestURI().startsWith("/api/guides/");
    }

    /**
     * ascunde id-urile numerice din adresă înainte să fie afișate în log
     */
    private String sanitizePath(String path) {
        return path.replaceAll("/\\d+(?=/|$)", "/{id}");
    }
}
