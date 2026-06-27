/** logica frontend din adoption.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie o cerere de adoptie si starea acesteia */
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

/** apeleaza endpoint-urile pentru cererile de adoptie */
@Injectable({
  providedIn: 'root'
})
export class AdoptionService {
  private apiUrl = `${API_BASE_URL}/adoptions`;

  /**
   * pregateste serviciul care comunica cu endpoint-urile pentru adoptii
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {}

  /**
   * trimite catre backend o cerere noua de adoptie
   *
   * @param adoption datele cererii completate de utilizator
   * @return un observable cu cererea de adoptie salvata
   */
  createAdoptionRequest(adoption: Adoption): Observable<Adoption> {
    return this.http.post<Adoption>(this.apiUrl, adoption);
  }

  /**
   * cere cererile de adoptie asociate unui animal
   *
   * @param animalId identificatorul animalului pentru care se cauta cererile
   * @return un observable cu lista cererilor de adoptie ale animalului
   */
  getAdoptionsByAnimal(animalId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/animal/${animalId}`);
  }

  /**
   * cere cererile de adoptie trimise de un utilizator
   *
   * @param userId identificatorul utilizatorului pentru care se cauta cererile
   * @return un observable cu lista cererilor trimise de utilizator
   */
  getAdoptionsByUser(userId: number): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(`${this.apiUrl}/user/${userId}`);
  }

  /**
   * cere toate cererile de adoptie, folosite in zona de administrare
   *
   * @return un observable cu lista completa a cererilor de adoptie
   */
  getAllAdoptions(): Observable<Adoption[]> {
    return this.http.get<Adoption[]>(this.apiUrl);
  }

  /**
   * aproba o cerere de adoptie si trimite mesajul de raspuns catre solicitant
   *
   * @param id identificatorul cererii care trebuie aprobata
   * @param responseMessage mesajul scris de administrator pentru solicitant
   * @return un observable cu cererea actualizata
   */
  approveAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'APPROVED',
      responseMessage
    });
  }

  /**
   * readuce o cerere aprobata in starea de asteptare
   *
   * @param id identificatorul cererii pentru care se retrage aprobarea
   * @param responseMessage mesajul explicativ trimis solicitantului
   * @return un observable cu cererea actualizata
   */
  revokeApprovalAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'PENDING',
      responseMessage
    });
  }

  /**
   * respinge o cerere de adoptie si pastreaza motivul trimis solicitantului
   *
   * @param id identificatorul cererii care trebuie respinsa
   * @param responseMessage mesajul de raspuns pentru solicitant
   * @return un observable cu cererea actualizata
   */
  rejectAdoption(id: number, responseMessage: string): Observable<Adoption> {
    return this.http.patch<Adoption>(`${this.apiUrl}/${id}`, {
      status: 'REJECTED',
      responseMessage
    });
  }

  /**
   * sterge o cerere de adoptie
   *
   * @param id identificatorul cererii care trebuie stearsa
   * @return un observable fara continut, folosit pentru confirmarea stergerii
   */
  deleteAdoption(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  /**
   * sterge cererile respinse ramase pentru un animal
   *
   * @param animalId identificatorul animalului pentru care se curata cererile respinse
   * @return un observable cu numarul cererilor sterse
   */
  cleanRejectedAdoptionsForAnimal(animalId: number): Observable<{ deletedCount: number }> {
    return this.http.delete<{ deletedCount: number }>(`${this.apiUrl}/animal/${animalId}/rejected`);
  }
}
