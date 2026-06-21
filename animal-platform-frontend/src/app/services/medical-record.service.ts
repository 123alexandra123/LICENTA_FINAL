import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';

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

@Injectable({
  providedIn: 'root'
})
export class MedicalRecordService {
  private apiUrl = `${API_BASE_URL}/medical-records`;

  constructor(private http: HttpClient) {}

  getAllRecords(): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(this.apiUrl);
  }

  getRecordsByAnimal(animalId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/animal/${animalId}`);
  }

  getRecordsByVet(vetId: number): Observable<MedicalRecord[]> {
    return this.http.get<MedicalRecord[]>(`${this.apiUrl}/vet/${vetId}`);
  }

  createRecord(record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.post<MedicalRecord>(this.apiUrl, record);
  }

  updateRecord(id: number, record: MedicalRecord): Observable<MedicalRecord> {
    return this.http.put<MedicalRecord>(`${this.apiUrl}/${id}`, record);
  }

  deleteRecord(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
