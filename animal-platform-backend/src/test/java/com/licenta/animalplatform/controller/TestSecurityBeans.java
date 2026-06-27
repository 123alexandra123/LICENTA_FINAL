package com.licenta.animalplatform.controller;

import com.licenta.animalplatform.security.JwtAuthenticationFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * furnizeaza componentele de securitate necesare testelor izolate de controller
 */
@TestConfiguration
class TestSecurityBeans {

    /**
     * creeaza filtrul JWT simplificat folosit numai in contextul testelor web
     */
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }
}
