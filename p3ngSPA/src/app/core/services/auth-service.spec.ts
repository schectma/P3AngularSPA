import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FormControl, FormGroup } from '@angular/forms';
import { AuthService, User } from './auth-service';

const USER: User = {
  id: 1,
  email: 'a@example.com',
  displayname: 'Ann',
  role: 'user',
};

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('restores an existing session', async () => {
    const done = service.restoreSession();

    http.expectOne('/api/user').flush(USER);

    await done;

    expect(service.currentUser()).toEqual(USER);
  });

  it('stays logged out when there is no session', async () => {
    const done = service.restoreSession();

    http.expectOne('/api/user').flush(null, {
      status: 401,
      statusText: 'Unauthorized',
    });

    await done;

    expect(service.isLoggedIn()).toBe(false);
  });

  it('stores the user on login', async () => {
    const done = service.login('a@example.com', 'password123');

    const req = http.expectOne('/api/login');

    expect(req.request.body).toEqual({
      email: 'a@example.com',
      password: 'password123',
    });

    req.flush({ user: USER });

    expect(await done).toEqual({ ok: true });
    expect(service.isLoggedIn()).toBe(true);
  });

  it('returns the server message when login fails', async () => {
    const done = service.login('a@example.com', 'wrong');

    http.expectOne('/api/login').flush(
      { error: { message: 'Wrong email or password' } },
      { status: 401, statusText: 'Unauthorized' },
    );

    expect(await done).toEqual({
      ok: false,
      error: 'Wrong email or password',
    });
  });

  it('clears the user on logout', async () => {
    const login = service.login('a@example.com', 'password123');

    http.expectOne('/api/login').flush({ user: USER });
    await login;

    const done = service.logout();

    http.expectOne('/api/logout').flush(null, {
      status: 204,
      statusText: 'No Content',
    });

    await done;

    expect(service.currentUser()).toBeNull();
  });

  it('checks whether an email is available', () => {
    let available: boolean | undefined;

    service.emailAvailable('a@example.com').subscribe(
      value => (available = value),
    );

    const req = http.expectOne(
      r => r.url === '/api/register/email-available',
    );

    expect(req.request.params.get('email')).toBe('a@example.com');

    req.flush({ available: false });

    expect(available).toBe(false);
  });

  // ---------- passwordExcludesWhitespace ----------

  describe('passwordExcludesWhitespace', () => {
    it('accepts a password without whitespace', () => {
      const control = new FormControl('password123');

      expect(service.passwordExcludesWhitespace(control)).toBeNull();
    });

    it('rejects a password containing a space', () => {
      const control = new FormControl('pass word123');

      expect(service.passwordExcludesWhitespace(control)).toEqual({
        noWhitespace: true,
      });
    });

    it('rejects a password containing a tab', () => {
      const control = new FormControl('pass\tword123');

      expect(service.passwordExcludesWhitespace(control)).toEqual({
        noWhitespace: true,
      });
    });

    it('rejects a password containing a newline', () => {
      const control = new FormControl('pass\nword123');

      expect(service.passwordExcludesWhitespace(control)).toEqual({
        noWhitespace: true,
      });
    });

    it('accepts an empty value', () => {
      const control = new FormControl('');

      expect(service.passwordExcludesWhitespace(control)).toBeNull();
    });

    it('accepts a null value', () => {
      const control = new FormControl(null);

      expect(service.passwordExcludesWhitespace(control)).toBeNull();
    });
  });

  // ---------- passwordsMatch ----------

  describe('passwordsMatch', () => {
    it('accepts matching passwords', () => {
      const group = new FormGroup({
        password: new FormControl('password123'),
        repeatPassword: new FormControl('password123'),
      });

      expect(service.passwordsMatch(group)).toBeNull();
    });

    it('rejects mismatched passwords', () => {
      const group = new FormGroup({
        password: new FormControl('password123'),
        repeatPassword: new FormControl('different123'),
      });

      expect(service.passwordsMatch(group)).toEqual({
        passwordMismatch: true,
      });
    });

    it('rejects a missing confirmation', () => {
      const group = new FormGroup({
        password: new FormControl('password123'),
        repeatPassword: new FormControl(''),
      });

      expect(service.passwordsMatch(group)).toEqual({
        passwordMismatch: true,
      });
    });
  });

  // ---------- newPasswordsMatch ----------

  describe('newPasswordsMatch', () => {
    it('accepts matching new passwords', () => {
      const group = new FormGroup({
        newPassword: new FormControl('newpassword123'),
        repeatPassword: new FormControl('newpassword123'),
      });

      expect(service.newPasswordsMatch(group)).toBeNull();
    });

    it('rejects mismatched new passwords', () => {
      const group = new FormGroup({
        newPassword: new FormControl('newpassword123'),
        repeatPassword: new FormControl('different123'),
      });

      expect(service.newPasswordsMatch(group)).toEqual({
        passwordMismatch: true,
      });
    });

    it('rejects a missing new password confirmation', () => {
      const group = new FormGroup({
        newPassword: new FormControl('newpassword123'),
        repeatPassword: new FormControl(''),
      });

      expect(service.newPasswordsMatch(group)).toEqual({
        passwordMismatch: true,
      });
    });
  });
});