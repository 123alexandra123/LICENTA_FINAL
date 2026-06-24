package com.licenta.animalplatform.config;

import com.licenta.animalplatform.service.AnimalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * corectează la pornirea aplicației valorile mai vechi ale statusurilor animalelor, astfel încât baza de date să folosească aceeași convenție peste tot
 */
@Component
public class AnimalStatusDataNormalizer implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(AnimalStatusDataNormalizer.class);

    private final AnimalService animalService;

    /**
     * construiește o instanță de AnimalStatusDataNormalizer și inițializează datele de care aceasta are nevoie
     */
    public AnimalStatusDataNormalizer(AnimalService animalService) {
        this.animalService = animalService;
    }

    /**
     * rulează normalizarea datelor imediat după inițializarea aplicației
     */
    @Override
    public void run(String... args) {
        int changed = animalService.normalizeAllStatusesInDatabase();
        logger.info("Normalized animal status rows: {}", changed);
    }
}
