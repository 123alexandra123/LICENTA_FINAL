import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';

export interface Adoption {
  id?: number;
  animalId: number;
  userId: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  message: string;
  responseMessage?: string;
  requestDate?: string;
  responseDate?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AdoptionService {
  private apiUrl = `${API_BASE_URL}/adoptions`;

  constructor(private http: HttpClient) {}

  createAdoptionRequest(adoption: Adoption): Observable<Adoption> {
    return this.http.post<Adoption>(this.apiUrl, adoption);
  }

  getAdoptionsByAnimal(animalId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/animal/${animalId}`);
  }

  getAdoptionsByUser(userId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/user/${userId}`);
  }

  getAllAdoptions(): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(this.apiUrl);
  }

  approveAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'APPROVED',
      responseMessage
    });
  }

  revokeApprovalAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'PENDING',
      responseMessage
    });
  }

  rejectAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'REJECTED',
      responseMessage
    });
  }

  deleteAdoption(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  cleanRejectedAdoptionsForAnimal(animalId: number): Observable<{ deletedCount: number }> {
    return this.http.delete<{ deletedCount: number }>(`${this.apiUrl}/animal/${animalId}/rejected`);
  }
}
