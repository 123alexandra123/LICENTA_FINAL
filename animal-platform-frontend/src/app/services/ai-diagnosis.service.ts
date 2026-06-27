/** logica frontend din ai-diagnosis.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie datele trimise catre diagnosticul ai */
export interface AiDiagnosisRequest {
  species: string;
  symptoms: string;
  age: number;
  temperature?: number;
  additionalInfo?: string;
}
/** descrie raspunsul structurat primit de la diagnosticul ai */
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

/** trimite datele clinice catre serviciul de diagnostic ai */
@Injectable({
  providedIn: 'root'
})
export class AiDiagnosisService {
  private apiUrl = `${API_BASE_URL}/ai/diagnose`;

  /**
   * pregateste serviciul care trimite datele clinice catre backend
   *
   * @param http clientul Angular folosit pentru cererile HTTP
   */
  constructor(private http: HttpClient) {}

  /**
   * trimite datele clinice catre backend pentru obtinerea diagnosticului orientativ
   *
   * @param request specia, simptomele si datele suplimentare introduse de utilizator
   * @return un observable cu diagnosticul, severitatea, urgenta si recomandarile primite
   */
  diagnose(request: AiDiagnosisRequest): Observable<AiDiagnosisResponse> {
    return this.http.post<AiDiagnosisResponse>(this.apiUrl, request);
  }
}
