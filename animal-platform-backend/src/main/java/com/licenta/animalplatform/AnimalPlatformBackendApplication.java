package com.licenta.animalplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * punctul de pornire al aplicatiei Spring Boot pentru platforma de ingrijire si adoptie a animalelor
 */
@SpringBootApplication
public class AnimalPlatformBackendApplication {

	/**
	 * porneste aplicatia si initializeaza contextul Spring
	 *
	 * @param args argumentele primite de aplicatie la pornire
	 */
	public static void main(String[] args) {
		SpringApplication.run(AnimalPlatformBackendApplication.class, args);
	}

}
