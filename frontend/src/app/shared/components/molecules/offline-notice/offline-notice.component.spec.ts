import { TestBed } from '@angular/core/testing';
import { OfflineNoticeComponent } from './offline-notice.component';

// NFR-UX-003: the notice tells the user that there is no connection and that nothing is saved.
describe('NFR-UX-003 offline notice', () => {
  function text(): string {
    const fixture = TestBed.createComponent(OfflineNoticeComponent);
    fixture.detectChanges();
    return (fixture.nativeElement as HTMLElement).textContent?.replace(/\s+/g, ' ').trim() ?? '';
  }

  it('NFR-UX-003 says in Spanish that there is no connection and nothing will be saved', () => {
    expect(text()).toBe('Sin conexión a internet. Nada se guardará hasta que vuelva la conexión.');
  });

  it('NFR-UX-003 never says that something was saved or will be sent later', () => {
    for (const claim of ['guardado', 'se enviará', 'pendiente']) {
      expect(text().toLowerCase()).not.toContain(claim);
    }
  });
});
