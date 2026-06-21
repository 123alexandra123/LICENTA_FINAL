import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Animal } from '../models/animal.model';
import { API_BASE_URL } from '../config/api.config';

@Injectable({
  providedIn: 'root'
})
export class AnimalService {
  private apiUrl = `${API_BASE_URL}/animals`;

  constructor(private http: HttpClient) { }


  getAllAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(this.apiUrl);
  }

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


  getAnimalById(id: number): Observable<Animal> {
    return this.http.get<Animal>(`${this.apiUrl}/${id}`);
  }


  getAvailableAnimals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/available`);
  }


  getAnimalsBySpecies(species: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/species/${encodeURIComponent(species.trim())}`);
  }


  getAnimalsByStatus(status: string): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${this.apiUrl}/status/${status}`);
  }


  createAnimal(animal: Animal): Observable<Animal> {
    return this.http.post<Animal>(this.apiUrl, animal);
  }


  updateAnimal(id: number, animal: Animal): Observable<Animal> {
    return this.http.put<Animal>(`${this.apiUrl}/${id}`, animal);
  }


  updateAnimalStatus(id: number, status: string): Observable<Animal> {
    return this.http.patch<Animal>(`${this.apiUrl}/${id}/status`, status);
  }


  deleteAnimal(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }


  uploadAnimalImage(file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.apiUrl}/upload-image`, formData);
  }
}
