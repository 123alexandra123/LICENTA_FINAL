package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.Animal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigura accesul la animalele salvate si la cautarile folosite in catalog
 */
@Repository
public interface AnimalRepository extends JpaRepository<Animal, Long> {

    /**
     * filtreaza animalele dupa specie
     *
     * @param species specia dupa care se cauta animalele
     * @return lista animalelor care au specia indicata
     */
    List<Animal> findBySpecies(String species);

    /**
     * incarca o singura data fiecare specie prezenta in catalog
     *
     * @return lista speciilor existente, fara valori duplicate
     */
    @Query("""
            select distinct a.species
            from Animal a
            where a.species is not null and trim(a.species) <> ''
            """)
    List<String> findDistinctSpecies();

    /**
     * filtreaza inregistrarile dupa starea lor curenta
     *
     * @param status statusul dupa care se cauta animalele
     * @return lista animalelor care au statusul indicat
     */
    List<Animal> findByStatus(String status);

    /**
     * filtreaza animalele dupa sex
     *
     * @param gender genul dupa care se cauta animalele
     * @return lista animalelor care au genul indicat
     */
    List<Animal> findByGender(String gender);

    /**
     * incarca animalele cu starea indicata, incepand cu cea mai recenta sosire
     *
     * @param status statusul dupa care se filtreaza animalele
     * @return lista animalelor cu statusul indicat, ordonata dupa data sosirii
     */
    List<Animal> findByStatusOrderByDateArrivedDesc(String status);
}
