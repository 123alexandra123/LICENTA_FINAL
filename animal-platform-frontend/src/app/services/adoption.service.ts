/** logica frontend din adoption.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie o cerere de adopție și starea acesteia */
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

/** apelează endpoint-urile pentru cererile de adopție */
@Injectable({
  providedIn: 'root'
})
export class AdoptionService {
  private apiUrl = `${API_BASE_URL}/adoptions`;

  constructor(private http: HttpClient) {}
  /** creează înregistrarea pentru create adoption request */
  createAdoptionRequest(adoption: Adoption): Observable<Adoption> {
    return this.http.post<Adoption>(this.apiUrl, adoption);
  }
  /** întoarce valoarea calculată pentru get adoptions by animal */
  getAdoptionsByAnimal(animalId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/animal/${animalId}`);
  }
  /** întoarce valoarea calculată pentru get adoptions by user */
  getAdoptionsByUser(userId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/user/${userId}`);
  }
  /** întoarce valoarea calculată pentru get all adoptions */
  getAllAdoptions(): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(this.apiUrl);
  }
  /** gestionează pasul approve adoption din fluxul componentei */
  approveAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'APPROVED',
      responseMessage
    });
  }
  /** gestionează pasul revoke approval adoption din fluxul componentei */
  revokeApprovalAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'PENDING',
      responseMessage
    });
  }
  /** gestionează pasul reject adoption din fluxul componentei */
  rejectAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'REJECTED',
      responseMessage
    });
  }
  /** șterge înregistrarea pentru delete adoption */
  deleteAdoption(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
  /** gestionează pasul clean rejected adoptions for animal din fluxul componentei */
  cleanRejectedAdoptionsForAnimal(animalId: number): Observable<{ deletedCount: number }> {
    return this.http.delete<{ deletedCount: number }>(`${this.apiUrl}/animal/${animalId}/rejected`);
  }
}
