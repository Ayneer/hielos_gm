// FR-ACC-001: the session over HTTP (ADR-009). Like PasswordsHttpService, it reveals the typed
// password only to build the body of the request (NFR-SEC-001). The backend leaves the token in
// the HttpOnly cookie HGM_SESSION, which the browser sends by itself because the API shares the
// origin; nothing here reads or keeps it. A rejection reaches the caller as ApiError through
// apiErrorInterceptor.

import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { ApiResponse, unwrapData } from '../../../../../core/http/api-response';
import { SessionsService } from '../interfaces/sessions.service.interface';
import { SignInRequestDto } from '../interfaces/requests/sign-in-request.dto';
import { SignInResponseDto } from '../interfaces/responses/sign-in-response.dto';
import { RawPassword } from '../../../shared/model/raw-password.model';
import { RoleAssignment } from '../../../../../shared/model/role-assignment.model';
import { RoleScope } from '../../../../../shared/model/role-scope.model';
import { UserSession } from '../../../../../shared/model/user-session.model';
import { VisibleSite } from '../../../../../shared/model/visible-site.model';

@Injectable()
export class SessionsHttpService extends SessionsService {
  private readonly httpClient = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);

  signIn(email: string, password: RawPassword): Observable<UserSession> {
    const body: SignInRequestDto = { email, password: password.reveal() };
    return this.httpClient
      .post<ApiResponse<SignInResponseDto>>(`${this.apiBaseUrl}/auth/login`, body)
      .pipe(
        unwrapData(),
        map((answer) => this.toSession(answer)),
      );
  }

  private toSession(answer: SignInResponseDto): UserSession {
    return new UserSession(
      answer.user.id,
      answer.user.name,
      answer.user.email,
      answer.roles.map((role) => new RoleAssignment(role.name, RoleScope[role.scope], role.siteId)),
      new Date(answer.expiresAt),
      answer.sites.map((site) => new VisibleSite(site.id, site.name)),
    );
  }
}
