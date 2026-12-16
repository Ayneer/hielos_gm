// FR-ACC-002: the title of the browser tab is the title of the route followed by the business name
// of the environment ("Recupera tu contraseña · Hielos G&M"), or only the business name when the
// route has none. Routes never write the name of the business.

import { inject, Injectable } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';
import { APP_ENVIRONMENT } from './app-environment';

@Injectable()
export class BusinessTitleStrategy extends TitleStrategy {
  private readonly title = inject(Title);
  private readonly appEnvironment = inject(APP_ENVIRONMENT);

  override updateTitle(snapshot: RouterStateSnapshot): void {
    const screenTitle = this.buildTitle(snapshot);
    const businessName = this.appEnvironment.businessName;
    this.title.setTitle(screenTitle ? `${screenTitle} · ${businessName}` : businessName);
  }
}
