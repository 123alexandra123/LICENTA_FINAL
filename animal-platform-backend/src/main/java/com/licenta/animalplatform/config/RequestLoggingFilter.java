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
 * inregistreaza informatiile esentiale despre cererile HTTP, fara a pastra date sensibile in loguri
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    /**
     * urmareste o cerere HTTP de la intrare pana la raspuns si noteaza in log cat a durat si ce status a primit
     *
     * @param request cererea HTTP primita de backend
     * @param response raspunsul HTTP pregatit de backend
     * @param filterChain lantul de filtre prin care cererea trebuie sa treaca mai departe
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
     * decide daca cererea merita pastrata in log, evitand zgomotul produs de citirile obisnuite
     *
     * @param request cererea HTTP verificata inainte de scrierea in log
     * @return true daca cererea trebuie scrisa in log, altfel false
     */
    private boolean shouldLog(HttpServletRequest request) {
        String method = request.getMethod();
        return (!"GET".equalsIgnoreCase(method) && !"OPTIONS".equalsIgnoreCase(method))
                || request.getRequestURI().startsWith("/api/guides/");
    }

    /**
     * ascunde id-urile numerice din adresa inainte sa fie afisate in log
     *
     * @param path adresa cererii HTTP care urmeaza sa fie afisata in log
     * @return adresa in care id-urile numerice sunt inlocuite cu un text generic
     */
    private String sanitizePath(String path) {
        return path.replaceAll("/\\d+(?=/|$)", "/{id}");
    }
}
