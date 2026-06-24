/** logica frontend din contact.service.ts */

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
/** descrie datele trimise prin formularul de contact */
export interface ContactPayload {
  name: string;
  email: string;
  subject: string;
  message: string;
}

/** trimite formularul de contact către backend */
@Injectable({
  providedIn: 'root'
})
export class ContactService {
  private apiUrl = `${API_BASE_URL}/contact`;

  constructor(private http: HttpClient) {}
  /** trimite mesajul completat în formularul de contact */
  sendContactForm(payload: ContactPayload): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(this.apiUrl, payload);
  }
}
