// FR-ACC-003: the session in force, kept in memory while it lasts (ADR-009). Nothing of it goes to
// the browser storage: on reload the guard reads it again from GET /auth/session, which answers
// with the same fields as the sign-in or with 401 SESSION_INVALID. The session lasts until its
// expiresAt; at that instant this service asks the backend and, if the session ended, opens the
// sign-in with the detail of the backend, so the screen does not stay open with its data. It lives
// in core because the guards, the session interceptor and the main layout use it, and none of them
// may import a module.
// FR-ORG-002: the session brings the sites that the user sees. Forgetting the session also clears
// what the tab kept in the browser storage, such as the active site, so the next user of the tab
// starts in the first site (ADR-011).

import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { NavigationBehaviorOptions, RedirectCommand, Router } from '@angular/router';
import { catchError, map, Observable, tap, throwError } from 'rxjs';
import { CurrentSessionResponseDto } from '../../shared/interfaces/current-session-response.dto';
import { ApiErrorCode } from '../../shared/model/api-error-code.model';
import { ApiError } from '../../shared/model/api-error.model';
import { RoleAssignment } from '../../shared/model/role-assignment.model';
import { RoleScope } from '../../shared/model/role-scope.model';
import { SessionEndedNotice } from '../../shared/model/session-ended-notice.model';
import { UserSession } from '../../shared/model/user-session.model';
import { VisibleSite } from '../../shared/model/visible-site.model';
import { API_BASE_URL } from '../http/api-base-url';
import { BrowserStorageService } from '../storage/browser-storage.service';
import { ApiResponse, unwrapData } from '../http/api-response';
import { sessionCheck } from './session-check.context';

@Injectable({ providedIn: 'root' })
export class CurrentSessionService {
  /** Where the user signs in again. */
  private static readonly SIGN_IN_URL = '/auth/login';

  /** A session that the backend still accepts after its expiresAt is checked again this late. */
  private static readonly RECHECK_MILLISECONDS = 60_000;

  private readonly httpClient = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);
  private readonly router = inject(Router);
  private readonly browserStorage = inject(BrowserStorageService);
  private readonly current = signal<UserSession | null>(null);
  private expiryTimer: ReturnType<typeof setTimeout> | null = null;
  private noSessionConfirmed = false;

  /** The session in memory, or null before reading it and after it ends. */
  readonly session = this.current.asReadonly();

  /** The name of the user who signed in, for the header. */
  readonly userName = computed(() => this.current()?.userName ?? '');

  /** True with a session in memory whose expiresAt has not arrived. */
  hasActiveSession(): boolean {
    const session = this.current();
    return session !== null && !session.isExpiredAt(new Date());
  }

  /**
   * True when the application already knows there is no session: it was closed or ended here, or
   * the backend said so. The sign-in then opens without asking the backend again, which on a slow
   * network would leave the main layout on screen after signing out.
   */
  knowsThereIsNoSession(): boolean {
    return this.noSessionConfirmed;
  }

  /** Reads the session in force from the backend and keeps it; a rejection reaches the caller. */
  restore(): Observable<UserSession> {
    return this.httpClient
      .get<ApiResponse<CurrentSessionResponseDto>>(`${this.apiBaseUrl}/auth/session`, {
        context: sessionCheck(),
      })
      .pipe(
        unwrapData(),
        map((answer) => CurrentSessionService.toSession(answer)),
        tap((session) => this.keep(session)),
        catchError((error: unknown) => {
          if (CurrentSessionService.endedMessage(error) !== null) {
            this.noSessionConfirmed = true;
          }
          return throwError(() => error);
        }),
      );
  }

  /**
   * The session ended while the user was working: forgets it and opens the sign-in with the
   * detail of the backend. It does nothing when the session was already forgotten.
   */
  end(message: string | null): void {
    if (this.current() === null) {
      return;
    }
    this.forget();
    void this.router.navigateByUrl(
      CurrentSessionService.SIGN_IN_URL,
      CurrentSessionService.noticeOptions(message),
    );
  }

  /**
   * Where a route goes when its check of the session failed: forgets the session and opens the
   * sign-in, with the detail of the backend only when a session in memory has just ended.
   */
  signInRedirect(error: unknown): RedirectCommand {
    const message = this.current() === null ? null : CurrentSessionService.endedMessage(error);
    this.forget();
    return new RedirectCommand(
      this.router.parseUrl(CurrentSessionService.SIGN_IN_URL),
      CurrentSessionService.noticeOptions(message),
    );
  }

  /**
   * Closes the session in the backend, which always answers 204 and clears the cookie, then
   * forgets it and opens the sign-in. If the backend cannot be reached the session stays.
   */
  signOut(): Observable<void> {
    return this.httpClient.post<void>(`${this.apiBaseUrl}/auth/logout`, null).pipe(
      map(() => undefined),
      tap(() => {
        this.forget();
        void this.router.navigateByUrl(CurrentSessionService.SIGN_IN_URL);
      }),
    );
  }

  private keep(session: UserSession): void {
    this.current.set(session);
    this.noSessionConfirmed = false;
    this.stopTimer();
    const left = session.millisecondsLeftAt(new Date());
    this.expiryTimer = setTimeout(
      () => this.checkAtExpiry(),
      left > 0 ? left : CurrentSessionService.RECHECK_MILLISECONDS,
    );
  }

  private checkAtExpiry(): void {
    this.expiryTimer = null;
    this.restore().subscribe({
      error: (error: unknown) => this.end(CurrentSessionService.endedMessage(error)),
    });
  }

  private forget(): void {
    this.stopTimer();
    this.current.set(null);
    this.noSessionConfirmed = true;
    this.browserStorage.clear();
  }

  private stopTimer(): void {
    if (this.expiryTimer !== null) {
      clearTimeout(this.expiryTimer);
      this.expiryTimer = null;
    }
  }

  /** The detail of the backend when it says the session ended; null for any other failure. */
  private static endedMessage(error: unknown): string | null {
    return error instanceof ApiError && error.code === ApiErrorCode.SESSION_INVALID
      ? error.message
      : null;
  }

  private static noticeOptions(message: string | null): NavigationBehaviorOptions {
    return message === null ? {} : { state: SessionEndedNotice.state(message) };
  }

  private static toSession(answer: CurrentSessionResponseDto): UserSession {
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
