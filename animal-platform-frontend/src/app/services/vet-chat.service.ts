/** logica frontend din vet-chat.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie un mesaj de chat folosit în conversații */
export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}
/** descrie diagnosticul formatat primit de la chatul veterinar */
export interface FormattedDiagnosis {
  primaryDiagnosis: string;
  rawDiagnosis?: string;
  confidence: number;
  lowConfidence?: boolean;
  urgencyLevel: string;
  severityLevel: string;
  probabilityLevel: string;
  differentialDiagnoses: string[];
  recommendedInvestigations: string[];
  initialManagement: string[];
}
/** descrie cererea trimisă către chatul veterinar */
export interface VetChatRequest {
  messages: ChatMessage[];
  animalName: string;
  animalDisplayName: string;
  runML?: boolean;
  language?: 'ro' | 'en';
}
/** descrie răspunsul întors de chatul veterinar */
export interface VetChatResponse {
  reply: string;
  formattedDiagnosis?: FormattedDiagnosis;
  error?: string;
  apiVersion?: string;
}

/** apelează serviciul de chat veterinar asistat de ai */
@Injectable({
  providedIn: 'root'
})
export class VetChatService {
  private readonly apiUrl = `${API_BASE_URL}/ai/vet-chat`;
  private readonly healthUrl = `${API_BASE_URL}/ai/vet-chat/health`;
  private readonly chatTimeoutMs = 600000;

  constructor(private http: HttpClient) {}
  /** trimite mesajul către serviciul de chat veterinar */
  chat(req: VetChatRequest): Observable<VetChatResponse> {
    return this.http.post<VetChatResponse>(this.apiUrl, req).pipe(timeout(this.chatTimeoutMs));
  }
  /** verifică starea serviciului extern */
  checkHealth(): Observable<any> {
    return this.http.get<any>(this.healthUrl).pipe(timeout(7000));
  }
}
