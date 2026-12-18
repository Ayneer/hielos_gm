import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { LoadingOverlayArgs } from '../../../arguments/loading-overlay.args';
import { LoadingOverlayComponent } from './loading-overlay.component';

// FR-ACC-003: a layer over the whole screen while an action that ends the screen is on its way,
// such as signing out. It announces the action to screen readers and blocks the pointer.

@Component({
  imports: [LoadingOverlayComponent],
  template: '<app-loading-overlay [args]="args()" />',
})
class LoadingOverlayHostComponent {
  readonly args = signal<LoadingOverlayArgs>({ message: 'Cerrando sesión…' });
}

describe('FR-ACC-003 LoadingOverlayComponent', () => {
  function render(): HTMLElement {
    const fixture = TestBed.createComponent(LoadingOverlayHostComponent);
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).querySelector('.app-loading-overlay')!;
  }

  it('FR-ACC-003 covers the screen with a spinner and the message of the action', () => {
    const overlay = render();

    expect(overlay).not.toBeNull();
    expect(overlay.querySelector('.spinner-border')?.getAttribute('aria-hidden')).toBe('true');
    expect(overlay.textContent?.trim()).toBe('Cerrando sesión…');
  });

  it('FR-ACC-003 announces the action to screen readers as busy', () => {
    const overlay = render();

    expect(overlay.getAttribute('role')).toBe('status');
    expect(overlay.getAttribute('aria-live')).toBe('polite');
    expect(overlay.getAttribute('aria-busy')).toBe('true');
  });
});
