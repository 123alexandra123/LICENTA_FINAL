package com.licenta.animalplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * expune fișierele încărcate de utilizatori ca resurse accesibile prin endpoint-ul dedicat
 */
@Configuration
public class FileUploadConfig implements WebMvcConfigurer {

    @Value("${app.upload-dir:${user.dir}/uploads}")
    private String uploadDir;

    /**
     * leagă adresele publice pentru încărcări de directorul în care sunt păstrate fișierele
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String normalizedUploadDir = uploadDir.endsWith("/") ? uploadDir : uploadDir + "/";
        String uploadPath = "file:" + normalizedUploadDir;

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath);
    }
}
