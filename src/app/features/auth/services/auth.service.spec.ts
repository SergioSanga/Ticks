import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import { RegisterRequest } from '../../../models';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AuthService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpController.verify());

  it('registers a user through the public registration endpoint', () => {
    const request: RegisterRequest = {
      username: 'jane.doe',
      email: 'jane@example.com',
      password: 'SecurePass123!',
      name: 'Jane Doe',
    };

    service.register(request).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.REGISTER}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual(request);
    httpRequest.flush({});
  });

  it('verifies an email using the token from the confirmation link', () => {
    service.verifyEmail({ token: 'verification-token' }).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.VERIFY_EMAIL}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual({ token: 'verification-token' });
    httpRequest.flush(null);
  });

  it('requests a new verification email for the pending account', () => {
    service.resendVerification({ email: 'jane@example.com' }).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.RESEND_VERIFICATION}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual({ email: 'jane@example.com' });
    httpRequest.flush(null);
  });
});
