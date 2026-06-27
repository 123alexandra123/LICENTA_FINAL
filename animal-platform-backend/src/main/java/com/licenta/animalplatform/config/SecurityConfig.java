package com.licenta.animalplatform.config;

import com.licenta.animalplatform.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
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

/**
 * reuneste regulile de securitate ale aplicatiei si stabileste ce rute sunt publice sau necesita un anumit rol
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * furnizeaza encoderul BCrypt folosit la salvarea si verificarea parolelor
     *
     * @return encoderul care cripteaza parolele inainte de salvare si le verifica la autentificare
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * construieste lantul de filtre si aplica regulile de autorizare pentru fiecare categorie de endpoint-uri
     *
     * @param http obiectul Spring Security folosit pentru configurarea rutelor, rolurilor si filtrelor
     * @return lantul de securitate folosit de aplicatie pentru cererile HTTP
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configure(http))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authz -> authz
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/animals/**").permitAll()
                .requestMatchers(HttpMethod.PATCH, "/api/animals/*/status").hasAnyRole("ADMIN", "VET")
                .requestMatchers("/api/animals/**").hasRole("ADMIN")
                .requestMatchers("/api/contact/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/ai/vet-chat/health").hasAnyRole("ADMIN", "VET")
                .requestMatchers("/api/ai/**").hasAnyRole("ADMIN", "VET")
                .requestMatchers(HttpMethod.GET, "/api/guides/**").authenticated()
                .requestMatchers("/uploads/**").permitAll()
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/users/vets/details").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users/role/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/profile").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/password").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/users/avatar").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/users/avatar").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/users/vets").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/users/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/users/*").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/medical-records/**").authenticated()
                .requestMatchers("/api/medical-records/**").hasAnyRole("ADMIN", "VET")
                .requestMatchers(HttpMethod.POST, "/api/adoptions/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/adoptions", "/api/adoptions/animal/**", "/api/adoptions/status/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/adoptions/user/**", "/api/adoptions/*").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/adoptions/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/adoptions/**").hasRole("ADMIN")
                .requestMatchers("/api/chat/**").authenticated()
                .requestMatchers("/api/adoption-messages/**").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .httpBasic(httpBasic -> httpBasic.disable())
            .formLogin(formLogin -> formLogin.disable());

        return http.build();
    }
}
