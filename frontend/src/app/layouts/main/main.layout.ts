// NFR-UX-003: the frame of every screen after signing in: header, main menu, notice without
// connection and the content of the route. A hamburger button opens and closes the menu on any
// screen. From 768 px (the md breakpoint of Bootstrap) the menu is a sidebar that starts open and
// collapses to a narrow rail with the icon of each option; choosing an option keeps it as it is.
// Below, it is a list under the header that starts closed and closes after choosing. Each
// functional requirement adds the entry of its screen, with the path of a 24 x 24 line icon.
// FR-ACC-003: the header shows who signed in and a button to sign out, which waits for the
// connection; if the session could not be closed it stays open and the layout says why. While
// signing out a loading layer covers the screen and the rest of the layout is inert, so no other
// control can be used or send anything to the backend.
// FR-ORG-003: an option may require a role of the organization; it shows only while the session in
// memory has it, so a user never sees an option the backend would refuse (the sites, only for the
// Administrator).
// FR-ORG-002: the header has the selector of the active site, always visible, with the sites of the
// session (ADR-011); on a phone it takes its own line under the title. Choosing a site makes it
// the active site of the tab. It waits while a change on a site or the sign-out is on its way. The
// option "Almacenamientos" opens the storage locations of the active site, only for the
// Administrator.

import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { APP_ENVIRONMENT } from '../../core/config/app-environment';
import { ConnectionStatusService } from '../../core/connection/connection-status.service';
import { ActiveSiteService } from '../../core/session/active-site.service';
import { CurrentSessionService } from '../../core/session/current-session.service';
import { AlertArgs } from '../../shared/arguments/alert.args';
import { LoadingOverlayArgs } from '../../shared/arguments/loading-overlay.args';
import { AlertComponent } from '../../shared/components/atoms/alert/alert.component';
import { LoadingOverlayComponent } from '../../shared/components/atoms/loading-overlay/loading-overlay.component';
import { OfflineNoticeComponent } from '../../shared/components/molecules/offline-notice/offline-notice.component';
import { ApiError } from '../../shared/model/api-error.model';
import { RoleName } from '../../shared/model/role-name.model';

@Component({
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    OfflineNoticeComponent,
    AlertComponent,
    LoadingOverlayComponent,
  ],
  selector: 'app-main-layout',
  styleUrl: './main.layout.scss',
  templateUrl: './main.layout.html',
})
export class MainLayout {
  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  protected readonly online = inject(ConnectionStatusService).online;
  private readonly currentSession = inject(CurrentSessionService);
  protected readonly userName = this.currentSession.userName;
  private readonly activeSite = inject(ActiveSiteService);
  protected readonly sites = this.activeSite.sites;
  protected readonly activeSiteId = computed(() => this.activeSite.siteIdForRequest());
  protected readonly signingOut = signal(false);
  protected readonly signOutError = signal<string | null>(null);
  protected readonly errorArgs: AlertArgs = { tone: 'danger' };
  protected readonly signingOutArgs: LoadingOverlayArgs = { message: 'Cerrando sesión…' };
  protected readonly menuOpen = signal(MainLayout.wideScreen());
  private static readonly MENU_ITEMS: readonly {
    label: string;
    path: string;
    icon: string;
    /** The role of the organization that the option needs; none for every user. */
    role?: RoleName;
  }[] = [
    { label: 'Inicio', path: '/', icon: 'M3 11l9-8 9 8M5 9.5V20h5v-6h4v6h5V9.5' },
    {
      label: 'Sedes',
      path: '/sites',
      icon: 'M3 21h18M5 21V7l7-4 7 4v14M9 21v-5h6v5M9 10h.01M15 10h.01',
      role: RoleName.ADMINISTRATOR,
    },
    {
      label: 'Almacenamientos',
      path: '/storage-locations',
      icon: 'M4 7l8-4 8 4v10l-8 4-8-4V7zM4 7l8 4 8-4M12 11v10',
      role: RoleName.ADMINISTRATOR,
    },
  ];

  protected readonly menuItems = computed(() => {
    const session = this.currentSession.session();
    return MainLayout.MENU_ITEMS.filter(
      (item) => item.role === undefined || session?.hasOrganizationRole(item.role) === true,
    );
  });

  /** The selector waits without sites, while a change on a site or the sign-out is on its way. */
  protected readonly siteSelectorDisabled = computed(
    () => this.sites().length === 0 || this.activeSite.locked() || this.signingOut(),
  );

  /** True on a computer: from the md breakpoint of Bootstrap. */
  private static wideScreen(): boolean {
    return window.matchMedia('(min-width: 768px)').matches;
  }

  protected toggleMenu(): void {
    if (this.signingOut()) {
      return;
    }
    this.menuOpen.update((open) => !open);
  }

  /**
   * Closes the session; on success the session service opens the sign-in, so the button stays
   * busy until this layout closes.
   */
  protected signOut(): void {
    if (!this.online() || this.signingOut()) {
      return;
    }
    this.signingOut.set(true);
    this.signOutError.set(null);
    this.currentSession.signOut().subscribe({
      error: (error: unknown) => {
        this.signingOut.set(false);
        this.signOutError.set((error instanceof ApiError ? error : ApiError.unknown()).message);
      },
    });
  }

  protected chooseSite(event: Event): void {
    this.activeSite.choose((event.target as HTMLSelectElement).value);
  }

  /** On a phone the list covers the screen, so it closes after choosing an option. */
  protected optionChosen(): void {
    if (!this.signingOut() && !MainLayout.wideScreen()) {
      this.menuOpen.set(false);
    }
  }
}
