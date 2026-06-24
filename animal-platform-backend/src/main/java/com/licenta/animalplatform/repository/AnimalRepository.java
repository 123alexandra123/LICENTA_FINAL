package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Animal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigură accesul la animalele salvate și la căutările folosite în catalog
 */
@Repository
public interface AnimalRepository extends JpaRepository<Animal, Long> {

    /**
     * filtrează animalele după specie
     */
    List<Animal> findBySpecies(String species);

    /**
     * încarcă o singură dată fiecare specie prezentă în catalog
     */
    @Query("""
            select distinct a.species
            from Animal a
            where a.species is not null and trim(a.species) <> ''
            """)
    List<String> findDistinctSpecies();

    /**
     * filtrează înregistrările după starea lor curentă
     */
    List<Animal> findByStatus(String status);

    /**
     * filtrează animalele după sex
     */
    List<Animal> findByGender(String gender);

    /**
     * încarcă animalele cu starea indicată, începând cu cea mai recentă sosire
     */
    List<Animal> findByStatusOrderByDateArrivedDesc(String status);
}
