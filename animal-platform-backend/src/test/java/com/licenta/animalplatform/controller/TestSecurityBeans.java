package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.security.JwtAuthenticationFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * furnizează componentele de securitate necesare testelor izolate de controller
 */
@TestConfiguration
class TestSecurityBeans {

    /**
     * creează filtrul JWT simplificat folosit numai în contextul testelor web
     */
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }
}
