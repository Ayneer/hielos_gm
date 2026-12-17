// FR-ACC-002: the password link over HTTP. Like SessionsHttpService, it reveals the typed password
// only to build the body of the request (NFR-SEC-001). Neither call needs a session or an
// Idempotency-Key; a failed answer reaches the caller as ApiError through apiErrorInterceptor.

import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_BASE_URL } from '../../../../core/http/api-base-url';
import { PasswordRecoveryRequestDto } from '../interfaces/requests/password-recovery-request.dto';
import { PasswordResetRequestDto } from '../interfaces/requests/password-reset-request.dto';
import { PasswordsService } from '../interfaces/passwords.service.interface';
import { NewPassword } from '../model/new-password.model';

@Injectable()
export class PasswordsHttpService extends PasswordsService {
  private readonly httpClient = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);

  requestRecoveryLink(email: string): Observable<void> {
    const body: PasswordRecoveryRequestDto = { email };
    return this.httpClient
      .post(`${this.apiBaseUrl}/auth/password-recovery`, body)
      .pipe(map(() => undefined));
  }

  saveNewPassword(token: string, password: NewPassword): Observable<void> {
    const body: PasswordResetRequestDto = { token, password: password.password.reveal() };
    return this.httpClient
      .post(`${this.apiBaseUrl}/auth/password-reset`, body)
      .pipe(map(() => undefined));
  }
}
