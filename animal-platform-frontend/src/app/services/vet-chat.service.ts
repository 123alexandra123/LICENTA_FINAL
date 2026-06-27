/** logica frontend din vet-chat.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie un mesaj de chat folosit in conversatii */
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
/** descrie cererea trimisa catre chatul veterinar */
export interface VetChatRequest {
  messages: ChatMessage[];
  animalName: string;
  animalDisplayName: string;
  runML?: boolean;
  language?: 'ro' | 'en';
}
/** descrie raspunsul intors de chatul veterinar */
export interface VetChatResponse {
  reply: string;
  formattedDiagnosis?: FormattedDiagnosis;
  error?: string;
  apiVersion?: string;
}

/** apeleaza serviciul de chat veterinar asistat de ai */
@Injectable({
  providedIn: 'root'
})
export class VetChatService {
  private readonly apiUrl = `${API_BASE_URL}/ai/vet-chat`;
  private readonly healthUrl = `${API_BASE_URL}/ai/vet-chat/health`;
  private readonly chatTimeoutMs = 600000;

  /**
   * pregateste serviciul care comunica cu asistentul veterinar conversational
   *
   * @param http clientul Angular folosit pentru cererile catre backend
   */
  constructor(private http: HttpClient) {}

  /**
   * trimite istoricul conversatiei catre asistentul veterinar
   *
   * @param req mesajele conversatiei si datele animalului pentru care se cere consultarea
   * @return un observable cu raspunsul asistentului si, cand exista suficiente date, diagnosticul formatat
   */
  chat(req: VetChatRequest): Observable<VetChatResponse> {
    return this.http.post<VetChatResponse>(this.apiUrl, req).pipe(timeout(this.chatTimeoutMs));
  }

  /**
   * verifica daca serviciul de chat veterinar este disponibil
   *
   * @return un observable cu starea serviciului si a modelelor folosite
   */
  checkHealth(): Observable<any> {
    return this.http.get<any>(this.healthUrl).pipe(timeout(7000));
  }
}
