import { TestBed } from '@angular/core/testing';
import { IndisponiblePage } from './indisponible-page';

describe('IndisponiblePage', () => {
  it('explique que la connexion est impossible et propose de réessayer', () => {
    const fixture = TestBed.createComponent(IndisponiblePage);
    const retry = vi
      .spyOn(fixture.componentInstance as unknown as { retry: () => void }, 'retry')
      .mockImplementation(() => undefined);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('[role="alert"] h1')?.textContent).toContain(
      'Service de connexion indisponible',
    );
    el.querySelector<HTMLButtonElement>('button')!.click();
    expect(retry).toHaveBeenCalled();
  });
});
