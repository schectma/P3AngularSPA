import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../../core/services/auth-service';
import { Auth } from './auth';

describe('Auth', () => {
  const service = { login: vi.fn(), register: vi.fn(), emailAvailable: vi.fn() };
  const router = { navigateByUrl: vi.fn() };
  const route = { snapshot: { queryParamMap: convertToParamMap({ returnUrl: '/cart' }) } };
  let component: any; // allows access to protected members

  beforeEach(() => {
    vi.resetAllMocks();
    service.login.mockResolvedValue({ ok: true });
    service.emailAvailable.mockReturnValue(of(true));

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: service },
        { provide: Router, useValue: router },
        { provide: ActivatedRoute, useValue: route },
      ],
    });
    component = TestBed.createComponent(Auth).componentInstance;
  });

  afterEach(() => vi.useRealTimers());

  it('switches mode and clears the old error', () => {
    component.formError.set('Old error');
    component.setMode('register');
    expect(component.mode()).toBe('register');
    expect(component.formError()).toBeNull();
  });

  it('rejects whitespace in the password', () => {
    const password = component.registerForm.controls.password;
    password.setValue('pass word123');
    expect(password.hasError('noWhitespace')).toBe(true);
  });

  it('detects mismatched passwords', () => {
    component.registerForm.patchValue({ password: 'password123', repeatPassword: 'other1234' });
    expect(component.registerForm.hasError('passwordMismatch')).toBe(true);
  });

  it('flags an email that is already taken', async () => {
    vi.useFakeTimers();
    service.emailAvailable.mockReturnValue(of(false));
    const email = component.registerForm.controls.email;
    email.setValue('a@example.com');
    await vi.advanceTimersByTimeAsync(400);
    expect(email.hasError('emailTaken')).toBe(true);
  });

  it('navigates to the return URL after login', async () => {
    component.loginForm.setValue({ email: 'a@example.com', password: 'password123' });
    await component.submitLogin();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/cart', { replaceUrl: true });
  });

  it('shows the error when login fails', async () => {
    service.login.mockResolvedValue({ ok: false, error: 'Wrong email or password' });
    component.loginForm.setValue({ email: 'a@example.com', password: 'nope' });
    await component.submitLogin();
    expect(component.formError()).toBe('Wrong email or password');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });
});