import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { provideRouter, TitleStrategy } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { APP_ENVIRONMENT } from './app-environment';
import { BusinessTitleStrategy } from './business-title.strategy';

// FR-ACC-002: the tab of the browser shows the title of the screen followed by the business name
// of the environment, so no route writes the name of the business.

@Component({ template: '' })
class EmptyComponent {}

describe('FR-ACC-002 BusinessTitleStrategy', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: APP_ENVIRONMENT, useValue: { name: 'qa', businessName: 'Hielos Prueba' } },
        { provide: TitleStrategy, useClass: BusinessTitleStrategy },
        provideRouter([
          { path: 'with-title', component: EmptyComponent, title: 'Recupera tu contraseña' },
          { path: 'without-title', component: EmptyComponent },
        ]),
      ],
    });
  });

  it('FR-ACC-002 adds the business name after the title of the screen', async () => {
    await RouterTestingHarness.create('/with-title');

    expect(TestBed.inject(Title).getTitle()).toBe('Recupera tu contraseña · Hielos Prueba');
  });

  it('FR-ACC-002 shows only the business name on a screen without title', async () => {
    await RouterTestingHarness.create('/without-title');

    expect(TestBed.inject(Title).getTitle()).toBe('Hielos Prueba');
  });
});
