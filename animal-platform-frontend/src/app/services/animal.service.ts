/** logica frontend din animal.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Animal } from '../models/animal.model';
import { API_BASE_URL } from '../config/api.config';

/** apelează endpoint-urile pentru catalogul și administrarea animalelor */
@Injectable({
  providedIn: 'root'
})
export class AnimalService {
  private apiUrl = `${API_BASE_URL}/animals`;

  constructor(private http: HttpClient) { }
  /** întoarce valoarea calculată pentru get all animals */
  getAllAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(this.apiUrl);
  }
  /** întoarce valoarea calculată pentru get distinct species */
  getDistinctSpecies(): Observable<string[]> {
    return this.http.get<string[]>(`${this.apiUrl}/species`);
  }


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
  /** întoarce valoarea calculată pentru get animal by id */
  getAnimalById(id: number): Observable<Animal> {
    return this.http.get<Animal>(`${this.apiUrl}/${id}`);
  }
  /** întoarce valoarea calculată pentru get available animals */
  getAvailableAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/available`);
  }
  /** întoarce valoarea calculată pentru get animals by species */
  getAnimalsBySpecies(species: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/species/${encodeURIComponent(species.trim())}`);
  }
  /** întoarce valoarea calculată pentru get animals by status */
  getAnimalsByStatus(status: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/status/${status}`);
  }
  /** creează înregistrarea pentru create animal */
  createAnimal(animal: Animal): Observable<Animal> {
    return this.http.post<Animal>(this.apiUrl, animal);
  }
  /** actualizează datele pentru update animal */
  updateAnimal(id: number, animal: Animal): Observable<Animal> {
    return this.http.put<Animal>(`${this.apiUrl}/${id}`, animal);
  }
  /** actualizează datele pentru update animal status */
  updateAnimalStatus(id: number, status: string): Observable<Animal> {
    return this.http.patch<Animal>(`${this.apiUrl}/${id}/status`, status);
  }
  /** șterge animalul după confirmarea utilizatorului */
  deleteAnimal(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
  /** gestionează pasul upload animal image din fluxul componentei */
  uploadAnimalImage(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/upload-image`, formData);
  }
}
