import { Location } from '@angular/common';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { FULL_ROUTES } from '../../../../core/constants';
import { AuthStore } from '../../../auth/store/auth.store';
import { SettingsComponent } from './settings.component';

describe('SettingsComponent', () => {
  const back = jest.fn();

  beforeEach(async () => {
    back.mockReset();

    await TestBed.configureTestingModule({
      imports: [SettingsComponent],
      providers: [
        provideRouter([]),
        { provide: Location, useValue: { back } },
        {
          provide: AuthStore,
          useValue: {
            isLoading: signal(false),
            logout: jest.fn(),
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
});
