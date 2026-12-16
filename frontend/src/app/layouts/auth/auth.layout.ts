// FR-ACC-002 and NFR-UX-003: the frame of the screens without a session: create, reset or recover
// the password, and later sign in (FR-ACC-001). It has the business name, the strip without
// connection and the content of the route in a centered card, without the main menu, which only
// makes sense after signing in. A template of atomic design (ADR-008).

import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { APP_ENVIRONMENT } from '../../core/config/app-environment';
import { ConnectionStatusService } from '../../core/connection/connection-status.service';
import { OfflineNoticeComponent } from '../../shared/components/molecules/offline-notice/offline-notice.component';

@Component({
  imports: [RouterOutlet, OfflineNoticeComponent],
  selector: 'app-auth-layout',
  styleUrl: './auth.layout.scss',
  templateUrl: './auth.layout.html',
})
export class AuthLayout {
  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  protected readonly online = inject(ConnectionStatusService).online;
}
