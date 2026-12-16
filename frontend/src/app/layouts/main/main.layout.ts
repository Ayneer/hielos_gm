// NFR-UX-003: the frame of every screen after signing in: header, main menu, notice without
// connection and the content of the route. A hamburger button opens and closes the menu on any
// screen. From 768 px (the md breakpoint of Bootstrap) the menu is a sidebar that starts open and
// collapses to a narrow rail with the icon of each option; choosing an option keeps it as it is.
// Below, it is a list under the header that starts closed and closes after choosing. Each
// functional requirement adds the entry of its screen, with the path of a 24 x 24 line icon.

import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { APP_ENVIRONMENT } from '../../core/config/app-environment';
import { ConnectionStatusService } from '../../core/connection/connection-status.service';
import { OfflineNoticeComponent } from '../../shared/components/molecules/offline-notice/offline-notice.component';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, OfflineNoticeComponent],
  selector: 'app-main-layout',
  styleUrl: './main.layout.scss',
  templateUrl: './main.layout.html',
})
export class MainLayout {
  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  protected readonly online = inject(ConnectionStatusService).online;
  protected readonly menuOpen = signal(MainLayout.wideScreen());
  protected readonly menuItems: readonly { label: string; path: string; icon: string }[] = [
    { label: 'Inicio', path: '/', icon: 'M3 11l9-8 9 8M5 9.5V20h5v-6h4v6h5V9.5' },
  ];

  /** True on a computer: from the md breakpoint of Bootstrap. */
  private static wideScreen(): boolean {
    return window.matchMedia('(min-width: 768px)').matches;
  }

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  /** On a phone the list covers the screen, so it closes after choosing an option. */
  protected optionChosen(): void {
    if (!MainLayout.wideScreen()) {
      this.menuOpen.set(false);
    }
  }
}
