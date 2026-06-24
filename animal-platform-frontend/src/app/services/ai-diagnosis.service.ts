/** logica frontend din ai-diagnosis.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie datele trimise către diagnosticul ai */
export interface AiDiagnosisRequest {
  species: string;
  symptoms: string;
  age: number;
  temperature?: number;
  additionalInfo?: string;
}
/** descrie răspunsul structurat primit de la diagnosticul ai */
export interface AiDiagnosisResponse {
  primaryDiagnosis: string;
  confidence: number;
  possibleConditions: string[];
  recommendedTreatments: string[];
  urgencyLevel: string;
  notes: string;

  probabilityLevel?: string;
  severityLevel?: string;
  differentialDiagnoses?: string[];
  aiModelVersion?: string;
}

/** trimite datele clinice către serviciul de diagnostic ai */
@Injectable({
  providedIn: 'root'
})
export class AiDiagnosisService {
  private apiUrl = `${API_BASE_URL}/ai/diagnose`;

  constructor(private http: HttpClient) {}
  /** gestionează pasul diagnose din fluxul componentei */
  diagnose(request: AiDiagnosisRequest): Observable<AiDiagnosisResponse> {
    return this.http.post<AiDiagnosisResponse>(this.apiUrl, request);
  }
}
