import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';

export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}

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

export interface VetChatRequest {
  messages: ChatMessage[];
  animalName: string;
  animalDisplayName: string;
  runML?: boolean;
  language?: 'ro' | 'en';
}

export interface VetChatResponse {
  reply: string;
  formattedDiagnosis?: FormattedDiagnosis;
  error?: string;
  apiVersion?: string;
}

@Injectable({
  providedIn: 'root'
})
export class VetChatService {
  private readonly apiUrl = `${API_BASE_URL}/ai/vet-chat`;
  private readonly healthUrl = `${API_BASE_URL}/ai/vet-chat/health`;
  private readonly chatTimeoutMs = 600000;

  constructor(private http: HttpClient) {}

  chat(req: VetChatRequest): Observable<VetChatResponse> {
    return this.http.post<VetChatResponse>(this.apiUrl, req).pipe(timeout(this.chatTimeoutMs));
  }

  checkHealth(): Observable<any> {
    return this.http.get<any>(this.healthUrl).pipe(timeout(7000));
  }
}
