import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { AuthService, User } from '../../core/services/auth-service';
import { UserDetails } from './user-details';

const USER: User = {
  id: 1,
  email: 'a@example.com',
  displayname: 'Ann',
  role: 'user',
};

describe('UserDetails', () => {
  let component: UserDetails;
  let fixture: ReturnType<typeof TestBed.createComponent<UserDetails>>;
  let http: HttpTestingController;

  let currentUser: ReturnType<typeof signal<User | null>>;
  let auth: {
    currentUser: () => User | null;
    passwordExcludesWhitespace: ReturnType<typeof vi.fn>;
    newPasswordsMatch: ReturnType<typeof vi.fn>;
    updateUser: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    currentUser = signal<User | null>(USER);

    auth = {
      currentUser: currentUser.asReadonly(),
      passwordExcludesWhitespace: vi.fn(control =>
        /\s/.test(control.value ?? '') ? { noWhitespace: true } : null,
      ),
      newPasswordsMatch: vi.fn(group =>
        group.get('newPassword')?.value === group.get('repeatPassword')?.value
          ? null
          : { passwordMismatch: true },
      ),
      updateUser: vi.fn(),
    };

    TestBed.configureTestingModule({
      imports: [UserDetails],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
      ],
    });

    fixture = TestBed.createComponent(UserDetails);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);

    fixture.detectChanges();

    http.expectOne(req =>
      req.url === '/api/listings' &&
      req.params.get('sellerId') === '1',
    ).flush({ content: [], totalPages: 0 });

    http.expectOne(req =>
      req.url === '/api/orders' &&
      req.params.get('role') === 'buyer',
    ).flush({ orders: [] });

    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
  });

  function setValidForm(overrides: Record<string, string> = {}) {
    component['form'].setValue({
      displayname: 'Ann Updated',
      email: 'a@example.com',
      currentPassword: 'current-password',
      newPassword: '',
      repeatPassword: '',
      ...overrides,
    });
  }

  it('should create', () => {
    expect(component).toBeTruthy();
    expect(component['editing']()).toBe(false);
  });

  it('should populate the form when editing starts', () => {
    component['startEdit']();

    expect(component['editing']()).toBe(true);
    expect(component['form'].getRawValue()).toEqual({
      displayname: USER.displayname,
      email: USER.email,
      currentPassword: '',
      newPassword: '',
      repeatPassword: '',
    });
  });

  it('should validate profile details and matching passwords', () => {
    setValidForm({
      displayname: '   ',
      newPassword: 'new-password',
      repeatPassword: 'different-password',
    });

    expect(component['form'].controls.displayname.hasError('pattern')).toBe(true);
    expect(component['form'].hasError('passwordMismatch')).toBe(true);
    expect(component['form'].invalid).toBe(true);
  });

  it('should show validation messages only after a control is touched', () => {
    component['form'].controls.email.setValue('invalid');

    expect(component['errorFor']('email')).toBeNull();

    component['form'].controls.email.markAsTouched();

    expect(component['errorFor']('email')).toBe('Enter a valid email address.');
  });

  it('should not submit an invalid form', async () => {
    setValidForm({ email: 'invalid' });

    await component['saveProfile']();

    expect(auth.updateUser).not.toHaveBeenCalled();
    expect(component['form'].controls.email.touched).toBe(true);
  });

  it('should report when no profile changes were made', async () => {
    setValidForm({
      displayname: USER.displayname,
      email: USER.email,
    });

    await component['saveProfile']();

    expect(auth.updateUser).not.toHaveBeenCalled();
    expect(component['profileError']()).toBe('No profile changes were made.');
  });

  it('should submit changed fields with normalized values', async () => {
    setValidForm({
      displayname: '  Ann Updated  ',
      email: 'NEW@EXAMPLE.COM',
      newPassword: 'new-password',
      repeatPassword: 'new-password',
    });

    auth.updateUser.mockResolvedValue({ ok: true });

    await component['saveProfile']();

    expect(auth.updateUser).toHaveBeenCalledWith({
      currentPassword: 'current-password',
      displayname: 'Ann Updated',
      email: 'new@example.com',
      newPassword: 'new-password',
    });

    expect(component['editing']()).toBe(false);
    expect(component['form'].controls.currentPassword.value).toBe('');
  });

  it('should display the service error when updating fails', async () => {
    setValidForm({ displayname: 'Ann Updated' });

    auth.updateUser.mockResolvedValue({
      ok: false,
      error: 'Incorrect current password.',
    });

    await component['saveProfile']();

    expect(component['profileError']()).toBe('Incorrect current password.');
    expect(component['editing']()).toBe(false);
  });

  it('should update listing filters and reset pagination', () => {
    component['listingPage'].set(2);

    component['setFilter']('active');

    expect(component['filter']()).toBe('active');
    expect(component['listingPage']()).toBe(0);
  });

  it('should update order role and reset pagination', () => {
    component['orderPage'].set(2);

    component['setOrderRole']('seller');

    expect(component['orderRole']()).toBe('seller');
    expect(component['orderPage']()).toBe(0);
  });
});