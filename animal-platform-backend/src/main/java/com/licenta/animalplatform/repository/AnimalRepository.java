package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Animal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnimalRepository extends JpaRepository<Animal, Long> {


    List<Animal> findBySpecies(String species);

    @Query("""
            select distinct a.species
            from Animal a
            where a.species is not null and trim(a.species) <> ''
            """)
    List<String> findDistinctSpecies();


    List<Animal> findByStatus(String status);


    List<Animal> findByGender(String gender);


    List<Animal> findByStatusOrderByDateArrivedDesc(String status);
}
