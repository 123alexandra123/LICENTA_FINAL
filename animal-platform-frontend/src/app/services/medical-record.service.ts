/** logica frontend din medical-record.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie o fișă medicală afișată sau salvată */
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

/** apelează endpoint-urile pentru fișele medicale */
@Injectable({
  providedIn: 'root'
})
export class MedicalRecordService {
  private apiUrl = `${API_BASE_URL}/medical-records`;

  constructor(private http: HttpClient) {}
  /** întoarce valoarea calculată pentru get all records */
  getAllRecords(): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(this.apiUrl);
  }
  /** întoarce valoarea calculată pentru get records by animal */
  getRecordsByAnimal(animalId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/animal/${animalId}`);
  }
  /** întoarce valoarea calculată pentru get records by vet */
  getRecordsByVet(vetId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/vet/${vetId}`);
  }
  /** creează înregistrarea pentru create record */
  createRecord(record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.post<MedicalRecord>(this.apiUrl, record);
  }
  /** actualizează datele pentru update record */
  updateRecord(id: number, record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.put<MedicalRecord>(`${this.apiUrl}/${id}`, record);
  }
  /** șterge înregistrarea pentru delete record */
  deleteRecord(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
