import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { FULL_ROUTES } from '../../../../core/constants';
import { AuthStore } from '../../store/auth.store';
import { ChangePasswordComponent } from './change-password.component';

describe('ChangePasswordComponent', () => {
  const changePassword = jest.fn();

  beforeEach(async () => {
    changePassword.mockReset();

    await TestBed.configureTestingModule({
      imports: [ChangePasswordComponent],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({ returnUrl: FULL_ROUTES.PROFILE }),
            },
          },
        },
        {
          provide: AuthStore,
          useValue: {
            isLoading: signal(false),
            error: signal<string | null>(null),
            changePassword,
          },
        },
      ],
    }).compileComponents();
  });

  it('should render visible password field icons', () => {
    const fixture = TestBed.createComponent(ChangePasswordComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.form-icon')).toHaveLength(3);
  });

  it('should return to the originating account page', () => {
    const fixture = TestBed.createComponent(ChangePasswordComponent);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.header__back').click();

    expect(router.navigateByUrl).toHaveBeenCalledWith(FULL_ROUTES.PROFILE);
  });

  it('should not submit mismatched passwords', async () => {
    const fixture = TestBed.createComponent(ChangePasswordComponent);
    fixture.componentInstance.form.setValue({
      currentPassword: 'current-password',
      newPassword: 'new-password',
      confirmPassword: 'different-password',
    });

    await fixture.componentInstance.onSubmit();

    expect(changePassword).not.toHaveBeenCalled();
  });
});
