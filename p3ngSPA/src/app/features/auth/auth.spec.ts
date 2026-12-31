import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../../core/services/auth-service';
import { Auth } from './auth';

describe('Auth', () => {
  const service = {
    login: vi.fn(),
    register: vi.fn(),
    emailAvailable: vi.fn(),
    passwordExcludesWhitespace: vi.fn(),
    passwordsMatch: vi.fn(),
  };

  const router = {
    navigateByUrl: vi.fn(),
  };

  const route = {
    snapshot: {
      queryParamMap: convertToParamMap({ returnUrl: '/cart' }),
    },
  };

  let component: any;

  beforeEach(() => {
    vi.resetAllMocks();

    service.login.mockResolvedValue({ ok: true });
    service.register.mockResolvedValue({ ok: true });
    service.emailAvailable.mockReturnValue(of(true));

    // Mock the shared validators with their expected behavior.
    service.passwordExcludesWhitespace.mockImplementation(control =>
      /\s/.test(control.value) ? { noWhitespace: true } : null,
    );

    service.passwordsMatch.mockImplementation(control => {
      const password = control.get('password')?.value;
      const repeatPassword = control.get('repeatPassword')?.value;

      return password === repeatPassword
        ? null
        : { passwordMismatch: true };
    });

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

  it('uses the shared whitespace password validator', () => {
    const password = component.registerForm.controls.password;

    password.setValue('pass word123');

    expect(service.passwordExcludesWhitespace).toHaveBeenCalled();
    expect(password.hasError('noWhitespace')).toBe(true);
  });

  it('uses the shared password matching validator', () => {
    component.registerForm.patchValue({
      password: 'password123',
      repeatPassword: 'other1234',
    });

    expect(service.passwordsMatch).toHaveBeenCalled();
    expect(component.registerForm.hasError('passwordMismatch')).toBe(true);
  });

  it('does not flag matching passwords', () => {
    component.registerForm.patchValue({
      password: 'password123',
      repeatPassword: 'password123',
    });

    expect(component.registerForm.hasError('passwordMismatch')).toBe(false);
  });

  it('flags an email that is already taken', async () => {
    vi.useFakeTimers();
    service.emailAvailable.mockReturnValue(of(false));

    const email = component.registerForm.controls.email;
    email.setValue('a@example.com');

    await vi.advanceTimersByTimeAsync(400);

    expect(service.emailAvailable).toHaveBeenCalledWith('a@example.com');
    expect(email.hasError('emailTaken')).toBe(true);
  });

  it('accepts an available email', async () => {
    vi.useFakeTimers();
    service.emailAvailable.mockReturnValue(of(true));

    const email = component.registerForm.controls.email;
    email.setValue('a@example.com');

    await vi.advanceTimersByTimeAsync(400);

    expect(email.hasError('emailTaken')).toBe(false);
    expect(email.valid).toBe(true);
  });

  it('allows registration when the email availability check fails', async () => {
    vi.useFakeTimers();
    service.emailAvailable.mockReturnValue(
      new (await import('rxjs')).Observable(subscriber => {
        subscriber.error(new Error('Network error'));
      }),
    );

    const email = component.registerForm.controls.email;
    email.setValue('a@example.com');

    await vi.advanceTimersByTimeAsync(400);

    expect(email.errors).toBeNull();
  });

  it('navigates to the return URL after login', async () => {
    component.loginForm.setValue({
      email: 'a@example.com',
      password: 'password123',
    });

    await component.submitLogin();

    expect(service.login).toHaveBeenCalledWith(
      'a@example.com',
      'password123',
    );
    expect(router.navigateByUrl).toHaveBeenCalledWith(
      '/cart',
      { replaceUrl: true },
    );
  });

  it('shows the error when login fails', async () => {
    service.login.mockResolvedValue({
      ok: false,
      error: 'Wrong email or password',
    });

    component.loginForm.setValue({
      email: 'a@example.com',
      password: 'nope',
    });

    await component.submitLogin();

    expect(component.formError()).toBe('Wrong email or password');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
  });

  it('submits registration with normalized email and display name', async () => {
    vi.useFakeTimers();

    component.registerForm.setValue({
      email: 'A@EXAMPLE.COM',
      displayName: '  Test User  ',
      password: 'password123',
      repeatPassword: 'password123',
    });

    await vi.advanceTimersByTimeAsync(400);

    expect(component.registerForm.valid).toBe(true);

    await component.submitRegister();

    expect(service.register).toHaveBeenCalledWith({
      email: 'a@example.com',
      displayname: 'Test User',
      password: 'password123',
    });

    expect(router.navigateByUrl).toHaveBeenCalledWith(
      '/cart',
      { replaceUrl: true },
    );
  });
});