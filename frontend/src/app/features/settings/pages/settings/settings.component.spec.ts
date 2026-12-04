import { Location } from '@angular/common';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { FULL_ROUTES } from '../../../../core/constants';
import { AuthStore } from '../../../auth/store/auth.store';
import { SettingsComponent } from './settings.component';
import { AuthService } from '../../../auth/services/auth.service';
import { of, throwError } from 'rxjs';
import { I18nService } from '../../../../core/services/i18n.service';

describe('SettingsComponent', () => {
  const back = jest.fn();

  beforeEach(async () => {
    back.mockReset();

    await TestBed.configureTestingModule({
      imports: [SettingsComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { getMfaStatus: () => of({ enabled: false }), setMfaEnabled: () => of({}) },
        },
        { provide: Location, useValue: { back } },
        {
          provide: AuthStore,
          useValue: {
            isLoading: signal(false),
            logout: jest.fn(),
          },
        },
        {
          provide: I18nService,
          useValue: {
            currentLanguage: signal('en'),
            setLanguage: jest.fn(),
          },
        },
      ],
    }).compileComponents();
  });

  it('should return to the previous page from the header', () => {
    const fixture = TestBed.createComponent(SettingsComponent);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.settings__back').click();

    expect(back).toHaveBeenCalledTimes(1);
  });

  it('keeps MFA disabled when the server rejects the change', async () => {
    jest
      .spyOn(TestBed.inject(AuthService), 'setMfaEnabled')
      .mockReturnValue(throwError(() => new Error('offline')));
    const fixture = TestBed.createComponent(SettingsComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const toggle = fixture.nativeElement.querySelector('[role="switch"]') as HTMLInputElement;
    toggle.click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(toggle.checked).toBe(false);
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain(
      'No pudimos actualizar'
    );
  });

  it('should preserve settings as the change-password return page', () => {
    const fixture = TestBed.createComponent(SettingsComponent);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.settings__option-btn').click();

    expect(router.navigate).toHaveBeenCalledWith([FULL_ROUTES.CHANGE_PASSWORD], {
      queryParams: { returnUrl: FULL_ROUTES.SETTINGS },
    });
  });

  it('opens workspace notification settings', () => {
    const fixture = TestBed.createComponent(SettingsComponent);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('.settings__option-btn');
    buttons[1].click();

    expect(router.navigate).toHaveBeenCalledWith([FULL_ROUTES.SETTINGS_NOTIFICATIONS]);
  });

  it('switches to Spanish when Español is selected', () => {
    const fixture = TestBed.createComponent(SettingsComponent);
    const i18n = TestBed.inject(I18nService);
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('.settings__lang-btn');
    buttons[0].click();

    expect(i18n.setLanguage).toHaveBeenCalledWith('es');
  });

  it('marks the active language as pressed', () => {
    const fixture = TestBed.createComponent(SettingsComponent);
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('.settings__lang-btn');
    expect(buttons[0].getAttribute('aria-pressed')).toBe('false');
    expect(buttons[1].getAttribute('aria-pressed')).toBe('true');
  });
});
