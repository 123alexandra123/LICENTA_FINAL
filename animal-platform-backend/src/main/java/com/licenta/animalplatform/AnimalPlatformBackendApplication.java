package com.licenta.animalplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * punctul de pornire al aplicației Spring Boot pentru platforma de îngrijire și adopție a animalelor
 */
@SpringBootApplication
public class AnimalPlatformBackendApplication {

	/**
	 * pornește aplicația și inițializează contextul Spring
	 */
	public static void main(String[] args) {
		SpringApplication.run(AnimalPlatformBackendApplication.class, args);
	}

}
