import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AlertArgs } from '../../../arguments/alert.args';
import { AlertComponent } from './alert.component';

// ADR-008: the alert atom shows a short message with the tone of Bootstrap that fits it.

@Component({
  imports: [AlertComponent],
  template: '<app-alert [args]="args()">Texto del aviso</app-alert>',
})
class AlertHostComponent {
  readonly args = signal<AlertArgs>({ tone: 'danger' });
}

function render(args: AlertArgs): HTMLElement {
  const fixture = TestBed.createComponent(AlertHostComponent);
  fixture.componentInstance.args.set(args);
  fixture.detectChanges();
  return (fixture.nativeElement as HTMLElement).querySelector('.alert') as HTMLElement;
}

describe('FR-ACC-002 AlertComponent', () => {
  it('FR-ACC-002 announces an error at once to screen readers', () => {
    const alert = render({ tone: 'danger' });

    expect(alert.classList).toContain('alert-danger');
    expect(alert.getAttribute('role')).toBe('alert');
    expect(alert.textContent?.trim()).toBe('Texto del aviso');
  });

  it('FR-ACC-002 shows success, warning and information without interrupting', () => {
    for (const tone of ['success', 'warning', 'info'] as const) {
      const alert = render({ tone });

      expect(alert.classList).toContain(`alert-${tone}`);
      expect(alert.getAttribute('role')).toBeNull();
    }
  });

  it('NFR-UX-003 can fill the width without rounded corners, as a strip', () => {
    expect(render({ tone: 'warning', strip: true }).classList).toContain('app-alert-strip');
    expect(render({ tone: 'warning' }).classList).not.toContain('app-alert-strip');
  });
});
