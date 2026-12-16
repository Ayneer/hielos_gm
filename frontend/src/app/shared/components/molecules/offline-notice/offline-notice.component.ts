// NFR-UX-003: the notice shown while there is no connection. It never says that something was
// saved or that it will be sent later: there is no offline mode (SPEC). A molecule of atomic
// design (ADR-008): the warning alert with its fixed text.

import { Component } from '@angular/core';
import { AlertComponent } from '../../atoms/alert/alert.component';

@Component({
  imports: [AlertComponent],
  selector: 'app-offline-notice',
  styleUrl: './offline-notice.component.scss',
  templateUrl: './offline-notice.component.html',
})
export class OfflineNoticeComponent {}
