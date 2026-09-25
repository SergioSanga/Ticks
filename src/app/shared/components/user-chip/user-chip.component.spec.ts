import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { AuthStore } from '../../../features/auth/store/auth.store';
import { UserChipComponent } from './user-chip.component';

describe('UserChipComponent', () => {
  let logout: jest.Mock;
  let userMock: jest.Mock;

  beforeEach(() => {
    logout = jest.fn().mockResolvedValue(undefined);
    userMock = jest.fn(() => ({
      id: 'user-1',
      name: 'Ana Garcia',
      username: 'ana',
      email: 'ana@example.com',
      status: 'online',
      createdAt: '',
      updatedAt: '',
    }));

    TestBed.configureTestingModule({
      imports: [UserChipComponent],
      providers: [
        provideHttpClient(),
        { provide: AuthStore, useValue: { user: userMock, logout } },
      ],
    });
  });

  function create(): ReturnType<typeof TestBed.createComponent<UserChipComponent>> {
    const fixture = TestBed.createComponent(UserChipComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('should create', () => {
    expect(create().componentInstance).toBeTruthy();
  });

  it('renders the user initials and name', () => {
    const fixture = create();
    const avatar = fixture.nativeElement.querySelector('.user-chip__avatar');
    expect(avatar.textContent.trim()).toBe('AG');
    expect(fixture.nativeElement.textContent).toContain('Ana Garcia');
  });

  it('renders fallbacks when there is no user', () => {
    userMock.mockReturnValue(null);
    const fixture = create();
    const avatar = fixture.nativeElement.querySelector('.user-chip__avatar');
    expect(avatar.textContent.trim()).toBe('U');
    expect(fixture.nativeElement.textContent).toContain('Usuario');
  });

  it('calls logout when the logout button is clicked', () => {
    const fixture = create();
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('.user-chip__logout');

    button.click();

    expect(logout).toHaveBeenCalled();
  });
});
