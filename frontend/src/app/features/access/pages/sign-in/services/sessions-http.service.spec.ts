import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { SignInResponseDto } from '../interfaces/responses/sign-in-response.dto';
import { RawPassword } from '../../../shared/model/raw-password.model';
import { RoleScope } from '../../../../../shared/model/role-scope.model';
import { UserSession } from '../../../../../shared/model/user-session.model';
import { VisibleSite } from '../../../../../shared/model/visible-site.model';
import { SessionsHttpService } from './sessions-http.service';

// FR-ACC-001: the HTTP call that signs in, as the OpenAPI contract describes it (ADR-009). The
// token travels only in the HttpOnly cookie, so the answer has nothing of it to keep.

const answer: SignInResponseDto = {
  user: {
    id: '0b6f2d1e-4a3c-4f5e-9d8b-7c6a5b4e3d2f',
    name: 'Ana Gómez',
    email: 'admin@hielosgm.co',
  },
  roles: [
    { name: 'ADMINISTRATOR', scope: 'ORGANIZATION', siteId: null },
    { name: 'SELLER', scope: 'SITE', siteId: '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f' },
  ],
  sites: [
    { id: 's-1', name: 'Sede norte' },
    { id: 's-2', name: 'Sede sur' },
  ],
  expiresAt: '2026-12-18T13:41:00-05:00',
};

describe('FR-ACC-001 SessionsHttpService', () => {
  let sessionsService: SessionsHttpService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
        SessionsHttpService,
      ],
    });
    sessionsService = TestBed.inject(SessionsHttpService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('FR-ACC-001 signs in with the email and the typed password and reads the envelope', async () => {
    const signedIn = firstValueFrom(
      sessionsService.signIn('admin@hielosgm.co', RawPassword.of(' Hielo-2026 secreto ')),
    );

    const request = httpTestingController.expectOne('/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      email: 'admin@hielosgm.co',
      password: ' Hielo-2026 secreto ',
    });
    expect(request.request.headers.has('Idempotency-Key')).toBe(false);
    request.flush({ data: answer });

    const session = await signedIn;
    expect(session).toBeInstanceOf(UserSession);
    expect(session.userId).toBe('0b6f2d1e-4a3c-4f5e-9d8b-7c6a5b4e3d2f');
    expect(session.userName).toBe('Ana Gómez');
    expect(session.userEmail).toBe('admin@hielosgm.co');
    expect(session.roles.map((role) => [role.name, role.scope, role.siteId])).toEqual([
      ['ADMINISTRATOR', RoleScope.ORGANIZATION, null],
      ['SELLER', RoleScope.SITE, '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f'],
    ]);
    expect(session.expiresAt.toISOString()).toBe('2026-12-18T18:41:00.000Z');
  });

  it('FR-ORG-002 keeps the sites that the user sees, in the order of the backend', async () => {
    const signedIn = firstValueFrom(
      sessionsService.signIn('admin@hielosgm.co', RawPassword.of('Hielo-2026 secreto')),
    );

    httpTestingController.expectOne('/api/v1/auth/login').flush({ data: answer });

    const session = await signedIn;
    expect(session.sites).toEqual([
      new VisibleSite('s-1', 'Sede norte'),
      new VisibleSite('s-2', 'Sede sur'),
    ]);
  });

  it('FR-ACC-001 passes on the rejection of the backend', async () => {
    const signedIn = firstValueFrom(
      sessionsService.signIn('admin@hielosgm.co', RawPassword.of('incorrecta')),
    );

    httpTestingController
      .expectOne('/api/v1/auth/login')
      .flush({ code: 'INVALID_CREDENTIALS' }, { status: 401, statusText: 'Unauthorized' });

    await expect(signedIn).rejects.toMatchObject({ status: 401 });
  });
});
