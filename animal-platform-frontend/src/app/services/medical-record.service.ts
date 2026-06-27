/** logica frontend din medical-record.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie o fisa medicala afisata sau salvata */
export interface MedicalRecord {
  id?: number;
  animalId: number;
  vetId: number;
  recordDate?: string;
  recordType: 'CHECKUP' | 'VACCINATION' | 'SURGERY' | 'EMERGENCY' | 'OTHER';
  symptoms?: string;
  diagnosis?: string;
  treatment?: string;
  notes?: string;
  medications?: string;
  isAiDiagnosis: boolean;
  aiConfidence?: number;
}

/** apeleaza endpoint-urile pentru fisele medicale */
@Injectable({
  providedIn: 'root'
})
export class MedicalRecordService {
  private apiUrl = `${API_BASE_URL}/medical-records`;

  /**
   * pregateste serviciul care comunica cu endpoint-urile pentru fise medicale
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {}

  /**
   * cere toate fisele medicale disponibile
   *
   * @return un observable cu lista fiselor medicale
   */
  getAllRecords(): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(this.apiUrl);
  }

  /**
   * cere istoricul medical al unui animal
   *
   * @param animalId identificatorul animalului pentru care se cauta fisele
   * @return un observable cu fisele medicale ale animalului
   */
  getRecordsByAnimal(animalId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/animal/${animalId}`);
  }

  /**
   * cere fisele completate de un medic veterinar
   *
   * @param vetId identificatorul medicului veterinar
   * @return un observable cu fisele medicale completate de acel medic
   */
  getRecordsByVet(vetId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/vet/${vetId}`);
  }

  /**
   * trimite catre backend o fisa medicala noua
   *
   * @param record datele fisei medicale completate in formular
   * @return un observable cu fisa medicala salvata
   */
  createRecord(record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.post<MedicalRecord>(this.apiUrl, record);
  }

  /**
   * actualizeaza o fisa medicala existenta
   *
   * @param id identificatorul fisei medicale
   * @param record noile date ale fisei
   * @return un observable cu fisa medicala actualizata
   */
  updateRecord(id: number, record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.put<MedicalRecord>(`${this.apiUrl}/${id}`, record);
  }

  /**
   * sterge o fisa medicala
   *
   * @param id identificatorul fisei medicale care trebuie stearsa
   * @return un observable fara continut, folosit pentru confirmarea stergerii
   */
  deleteRecord(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
