package com.licenta.animalplatform.config;

import com.licenta.animalplatform.service.AnimalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AnimalStatusDataNormalizer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(AnimalStatusDataNormalizer.class);

    private final AnimalService animalService;

    public AnimalStatusDataNormalizer(AnimalService animalService) {
        this.animalService = animalService;
    }

    @Override
    public void run(String... args) {
        int changed = animalService.normalizeAllStatusesInDatabase();
        logger.info("Normalized animal status rows: {}", changed);
    }
}
