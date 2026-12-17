import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { API_BASE_URL } from '../../../../core/http/api-base-url';
import { NewPassword } from '../model/new-password.model';
import { PasswordsHttpService } from './passwords-http.service';

// FR-ACC-002: the HTTP calls of the password link, as the OpenAPI contract describes them.

describe('FR-ACC-002 PasswordsHttpService', () => {
  let passwordsService: PasswordsHttpService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
        PasswordsHttpService,
      ],
    });
    passwordsService = TestBed.inject(PasswordsHttpService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('FR-ACC-002 asks for a recovery link with the email and completes on 202', async () => {
    const sent = firstValueFrom(passwordsService.requestRecoveryLink('ana@hielosgm.co'));

    const request = httpTestingController.expectOne('/api/v1/auth/password-recovery');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'ana@hielosgm.co' });
    request.flush(null, { status: 202, statusText: 'Accepted' });

    await expect(sent).resolves.toBeUndefined();
  });

  it('FR-ACC-002 saves the new password with the token of the link and completes on 204', async () => {
    const saved = firstValueFrom(
      passwordsService.saveNewPassword('link-token', NewPassword.of('Hielo-2026 secreto')),
    );

    const request = httpTestingController.expectOne('/api/v1/auth/password-reset');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ token: 'link-token', password: 'Hielo-2026 secreto' });
    request.flush(null, { status: 204, statusText: 'No Content' });

    await expect(saved).resolves.toBeUndefined();
  });

  it('FR-ACC-002 passes on the failed answer of the backend', async () => {
    const saved = firstValueFrom(
      passwordsService.saveNewPassword('used-token', NewPassword.of('Hielo-2026 secreto')),
    );

    httpTestingController
      .expectOne('/api/v1/auth/password-reset')
      .flush({ code: 'PASSWORD_LINK_INVALID' }, { status: 400, statusText: 'Bad Request' });

    await expect(saved).rejects.toMatchObject({ status: 400 });
  });
});
