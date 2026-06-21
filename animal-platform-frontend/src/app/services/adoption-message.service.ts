import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';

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

@Injectable({
  providedIn: 'root'
})
export class AdoptionMessageService {
  private apiUrl = `${API_BASE_URL}/adoption-messages`;

  constructor(private http: HttpClient) {}

  sendMessage(message: AdoptionMessage): Observable<AdoptionMessage> {
    return this.http.post<AdoptionMessage>(this.apiUrl, message);
  }

  getMessagesByAdoption(adoptionId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/adoption/${adoptionId}`);
  }

  getMessagesBySender(senderId: number): Observable<AdoptionMessage[]> {
    return this.http.get<AdoptionMessage[]>(`${this.apiUrl}/sender/${senderId}`);
  }

  markAsRead(messageId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${messageId}/read`, {});
  }

  markAllAsRead(adoptionId: number): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/adoption/${adoptionId}/read-all`, {});
  }
}
