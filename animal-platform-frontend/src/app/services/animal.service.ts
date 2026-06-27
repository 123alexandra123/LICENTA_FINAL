/** logica frontend din animal.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Animal } from '../models/animal.model';
import { API_BASE_URL } from '../config/api.config';

/** apeleaza endpoint-urile pentru catalogul si administrarea animalelor */
@Injectable({
  providedIn: 'root'
})
export class AnimalService {
  private apiUrl = `${API_BASE_URL}/animals`;

  /**
   * pregateste serviciul care trimite cereri HTTP catre endpoint-urile pentru animale
   *
   * @param http clientul Angular folosit pentru comunicarea cu backend-ul
   */
  constructor(private http: HttpClient) { }

  /**
   * cere de la backend lista completa a animalelor
   *
   * @return un observable care va contine animalele primite de la backend
   */
  getAllAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(this.apiUrl);
  }

  /**
   * cere de la backend speciile existente in catalog
   *
   * @return un observable cu lista speciilor disponibile pentru filtrare
   */
  getDistinctSpecies(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/species`);
  }


  /**
   * trimite filtrele selectate in interfata si cere animalele care le respecta
   *
   * @param filters valorile alese de utilizator pentru specie, status, varsta, gen sau text de cautare
   * @return un observable cu lista animalelor filtrate de backend
   */
  getFilteredAnimals(filters: {
    species?: string;
    status?: string;
    ageMin?: number;
    ageMax?: number;
    gender?: string;
    query?: string;
  }): Observable<Animal[]> {
    let params: any = {};
    if (filters.species) params.species = filters.species;
    if (filters.status) params.status = filters.status;
    if (filters.ageMin !== undefined) params.ageMin = filters.ageMin.toString();
    if (filters.ageMax !== undefined) params.ageMax = filters.ageMax.toString();
    if (filters.gender) params.gender = filters.gender;
    if (filters.query) params.query = filters.query;

    return this.http.get<Animal[]>(this.apiUrl, { params });
  }

  /**
   * cere detaliile unui animal dupa identificatorul lui
   *
   * @param id identificatorul animalului selectat
   * @return un observable cu datele animalului gasit
   */
  getAnimalById(id: number): Observable<Animal> {
    return this.http.get<Animal>(`${this.apiUrl}/${id}`);
  }

  /**
   * cere animalele care pot fi adoptate in acel moment
   *
   * @return un observable cu animalele disponibile pentru adoptie
   */
  getAvailableAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/available`);
  }

  /**
   * cere animalele care apartin unei anumite specii
   *
   * @param species specia aleasa pentru filtrare
   * @return un observable cu animalele din specia indicata
   */
  getAnimalsBySpecies(species: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/species/${encodeURIComponent(species.trim())}`);
  }

  /**
   * cere animalele care au un anumit status
   *
   * @param status statusul dupa care se face filtrarea
   * @return un observable cu animalele care au statusul primit
   */
  getAnimalsByStatus(status: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/status/${status}`);
  }

  /**
   * trimite catre backend datele unui animal nou
   *
   * @param animal datele completate in formularul de adaugare
   * @return un observable cu animalul salvat de backend
   */
  createAnimal(animal: Animal): Observable<Animal> {
    return this.http.post<Animal>(this.apiUrl, animal);
  }

  /**
   * trimite catre backend modificarile facute pentru un animal existent
   *
   * @param id identificatorul animalului care trebuie actualizat
   * @param animal noile date ale animalului
   * @return un observable cu animalul actualizat
   */
  updateAnimal(id: number, animal: Animal): Observable<Animal> {
    return this.http.put<Animal>(`${this.apiUrl}/${id}`, animal);
  }

  /**
   * schimba statusul unui animal, de exemplu disponibil, adoptat sau in tratament
   *
   * @param id identificatorul animalului pentru care se schimba statusul
   * @param status noul status ales pentru animal
   * @return un observable cu animalul dupa schimbarea statusului
   */
  updateAnimalStatus(id: number, status: string): Observable<Animal> {
    return this.http.patch<Animal>(`${this.apiUrl}/${id}/status`, status);
  }

  /**
   * cere backend-ului sa stearga animalul indicat
   *
   * @param id identificatorul animalului care trebuie sters
   * @return un observable fara continut, folosit doar pentru confirmarea stergerii
   */
  deleteAnimal(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  /**
   * incarca imaginea aleasa pentru un animal si o trimite ca formular multipart
   *
   * @param file fisierul imagine selectat de utilizator
   * @return un observable cu adresa imaginii salvate de backend
   */
  uploadAnimalImage(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/upload-image`, formData);
  }
}
