package com.licenta.animalplatform.config;

import com.licenta.animalplatform.service.AnimalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * corecteaza la pornirea aplicatiei valorile mai vechi ale statusurilor animalelor, astfel incat baza de date sa foloseasca aceeasi conventie peste tot
 */
@Component
public class AnimalStatusDataNormalizer implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(AnimalStatusDataNormalizer.class);

    private final AnimalService animalService;

    /**
     * construieste normalizatorul care foloseste serviciul de animale pentru corectarea statusurilor vechi
     *
     * @param animalService serviciul care stie sa normalizeze statusurile animalelor din baza de date
     */
    public AnimalStatusDataNormalizer(AnimalService animalService) {
        this.animalService = animalService;
    }

    /**
     * ruleaza normalizarea datelor imediat dupa initializarea aplicatiei
     *
     * @param args argumentele primite la pornirea aplicatiei, nefolosite aici
     */
    @Override
    public void run(String... args) {
        int changed = animalService.normalizeAllStatusesInDatabase();
        logger.info("Normalized animal status rows: {}", changed);
    }
}
