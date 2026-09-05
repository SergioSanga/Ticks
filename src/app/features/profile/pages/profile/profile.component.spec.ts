import { Location } from '@angular/common';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { UserStatus } from '../../../../models';
import { AuthStore } from '../../../auth/store/auth.store';
import { ProfileComponent } from './profile.component';

describe('ProfileComponent', () => {
  const back = jest.fn();

  beforeEach(async () => {
    back.mockReset();

    await TestBed.configureTestingModule({
      imports: [ProfileComponent],
      providers: [
        provideRouter([]),
        { provide: Location, useValue: { back } },
        {
          provide: AuthStore,
          useValue: {
            user: signal({
              name: 'Ada Lovelace',
              username: 'ada',
              email: 'ada@example.com',
              roleName: 'Admin',
              phone: '70000000',
              status: UserStatus.ONLINE,
            }),
            isLoading: signal(false),
            error: signal<string | null>(null),
            clearError: jest.fn(),
            updateUsername: jest.fn(),
            updateStatus: jest.fn(),
            logout: jest.fn(),
          },
        },
      ],
    }).compileComponents();
  });

  it('should show the account identity without role or phone', () => {
    const fixture = TestBed.createComponent(ProfileComponent);
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent;

    expect(text).toContain('Ada Lovelace');
    expect(text).toContain('ada@example.com');
    expect(text).not.toContain('Rol');
    expect(text).not.toContain('Teléfono');
  });

  it('should return to the previous page from the header', () => {
    const fixture = TestBed.createComponent(ProfileComponent);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.profile__back').click();

    expect(back).toHaveBeenCalledTimes(1);
  });
});
