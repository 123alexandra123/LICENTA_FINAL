package com.licenta.animalplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * expune fisierele incarcate de utilizatori ca resurse accesibile prin endpoint-ul dedicat
 */
@Configuration
public class FileUploadConfig implements WebMvcConfigurer {

    @Value("${app.upload-dir:${user.dir}/uploads}")
    private String uploadDir;

    /**
     * leaga adresele publice pentru incarcari de directorul in care sunt pastrate fisierele
     *
     * @param registry obiectul Spring MVC in care se inregistreaza ruta publica pentru fisierele incarcate
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String normalizedUploadDir = uploadDir.endsWith("/") ? uploadDir : uploadDir + "/";
        String uploadPath = "file:" + normalizedUploadDir;

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath);
    }
}
