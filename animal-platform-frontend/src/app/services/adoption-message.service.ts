/** logica frontend din adoption-message.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie un mesaj trimis în cadrul unei adopții */
export interface AdoptionMessage {
  id?: number;
  adoptionId: number;
  senderId: number;
  senderName: string;
  senderRole: string;
  message: string;
  sentAt?: string;
  isRead?: boolean;
}

/** apelează endpoint-urile pentru mesajele legate de adopții */
@Injectable({
  providedIn: 'root'
})
export class AdoptionMessageService {
  private apiUrl = `${API_BASE_URL}/adoption-messages`;

  constructor(private http: HttpClient) {}
  /** trimite mesajul către conversația activă */
  sendMessage(message: AdoptionMessage): Observable<AdoptionMessage> {
    return this.http.post<AdoptionMessage>(this.apiUrl, message);
  }
  /** întoarce valoarea calculată pentru get messages by adoption */
  getMessagesByAdoption(adoptionId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/adoption/${adoptionId}`);
  }
  /** întoarce valoarea calculată pentru get messages by sender */
  getMessagesBySender(senderId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/sender/${senderId}`);
  }
  /** marchează starea pentru mark as read */
  markAsRead(messageId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${messageId}/read`, {});
  }
  /** marchează starea pentru mark all as read */
  markAllAsRead(adoptionId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/adoption/${adoptionId}/read-all`, {});
  }
}
