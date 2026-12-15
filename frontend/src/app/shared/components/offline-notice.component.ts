// NFR-UX-003: the notice shown while there is no connection. It never says that something was
// saved or that it will be sent later: there is no offline mode (SPEC).

import { Component } from '@angular/core';

@Component({
  selector: 'app-offline-notice',
  styleUrl: './offline-notice.component.scss',
  templateUrl: './offline-notice.component.html',
})
export class OfflineNoticeComponent {}
