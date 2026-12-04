import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { WelcomeComponent } from './welcome.component';
import { AuthStore } from '../../../auth/store/auth.store';

describe('WelcomeComponent', () => {
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WelcomeComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        {
          provide: AuthStore,
          useValue: {
            user: jest.fn(() => ({
              id: 'user-1',
              name: 'Ana Garcia',
              username: 'ana',
              email: 'ana@example.com',
              status: 'online',
              createdAt: '',
              updatedAt: '',
            })),
            logout: jest.fn().mockResolvedValue(undefined),
          },
        },
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
  });

  function create(): ReturnType<typeof TestBed.createComponent<WelcomeComponent>> {
    const fixture = TestBed.createComponent(WelcomeComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('should create', () => {
    expect(create().componentInstance).toBeTruthy();
  });

  it('should render the welcome title', () => {
    const fixture = create();
    expect(fixture.nativeElement.textContent).toContain('Bienvenido a Ticks');
  });

  it('should render three feature cards', () => {
    const fixture = create();
    const cards = fixture.nativeElement.querySelectorAll('.welcome__card');
    expect(cards.length).toBe(3);
  });

  it('should render the logged-in user chip', () => {
    const fixture = create();
    expect(fixture.nativeElement.textContent).toContain('Ana Garcia');
    expect(fixture.nativeElement.querySelector('.user-chip__avatar').textContent.trim()).toBe('AG');
  });

  it('should navigate to workspace create on onCreateWorkspace', () => {
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = create();

    fixture.componentInstance.onCreateWorkspace();

    expect(router.navigate).toHaveBeenCalledWith(['/workspace', 'create']);
  });

  it('should navigate to workspace select on onJoinWorkspace', () => {
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = create();

    fixture.componentInstance.onJoinWorkspace();

    expect(router.navigate).toHaveBeenCalledWith(['/workspace', 'select']);
  });
});
