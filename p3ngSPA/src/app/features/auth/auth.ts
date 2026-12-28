import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, AsyncValidatorFn, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { catchError, map, of, switchMap, timer } from 'rxjs';
import { AuthService } from '../../core/services/auth-service';

type Mode = 'login' | 'register';

function passwordsMatch(group: AbstractControl): ValidationErrors | null {
  return group.get('password')?.value === group.get('repeatPassword')?.value
    ? null
    : { passwordMismatch: true };
}

function passwordExcludesWhitespace(control: AbstractControl): ValidationErrors | null {
  return /\s/.test(control.value ?? '') ? { noWhitespace: true } : null;
}

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-auth',
  styleUrl: './auth.css',
  templateUrl: './auth.html',
})
export class Auth {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected mode = signal<Mode>('login');
  protected visiblePasswords = signal<Record<string, boolean>>({});
  protected formError = signal<string | null>(null);
  protected submitting = signal(false);

  protected loginForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  // wait for a pause in typing, cancels the reset check on change.
  private readonly emailAvailable: AsyncValidatorFn = control =>
    timer(400).pipe(
      switchMap(() => this.auth.emailAvailable(control.value.trim().toLocaleLowerCase())),
      map(available => (available ? null : { emailTaken: true })),
      // If the check itself fails, let the server decide at submit time.
      catchError(() => of(null)),
    );

  protected registerForm = this.fb.nonNullable.group(
    {
      email: [
        '',
        [Validators.required, Validators.email, Validators.maxLength(254)],
        [this.emailAvailable],
      ],
      displayName: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(50)]],
      password: ['', [
        Validators.required, Validators.minLength(8), Validators.maxLength(72),
        passwordExcludesWhitespace,
      ]],
      repeatPassword: ['', [Validators.required]],
    },
    { validators: passwordsMatch },
  );

  private readonly emailStatus = toSignal(this.registerForm.controls.email.statusChanges);

  private readonly registerMessages: Record<string, Record<string, string>> = {
    email: {
      required: 'Email is required.',
      email: 'Enter a valid email address.',
      maxlength: 'Email is too long.',
      emailTaken: 'That email is already in use.',
    },
    displayName: {
      required: 'Display name is required.',
      pattern: 'Display name cannot be blank.',
      maxlength: 'Display name cannot exceed 50 characters.',
    },
    password: {
      required: 'Password is required.',
      minlength: 'Password must be at least 8 characters.',
      maxlength: 'Password cannot exceed 72 characters.',
      noWhitespace: 'Password cannot include whitespace characters.',
    },
    repeatPassword: { required: 'Please confirm your password.' },
  };

  protected errorFor(name: string): string | null {
    this.emailStatus();
    const control = this.registerForm.get(name);
    if (!control?.touched) return null;

    if (control.errors) {
      const key = Object.keys(control.errors)[0];
      return this.registerMessages[name]?.[key] ?? 'This value is not valid.';
    }

    if (name === 'repeatPassword' && this.registerForm.hasError('passwordMismatch')) {
      return 'Passwords do not match.';
    }
    return null;
  }

  setMode(mode: Mode) {
    this.formError.set(null);
    this.visiblePasswords.set({});
    this.mode.set(mode);
  }

  isPasswordVisible(id: string): boolean {
    return !!this.visiblePasswords()[id];
  }

  togglePassword(id: string) {
    this.visiblePasswords.update(current => ({ ...current, [id]: !current[id] }));
  }

  async submitLogin() {
    if (this.loginForm.invalid || this.submitting()) return;
    this.formError.set(null);
    this.submitting.set(true);
    try {
      const { email, password } = this.loginForm.getRawValue();
      const result = await this.auth.login(email.trim().toLocaleLowerCase(), password);
      if (!result.ok) {
        this.formError.set(result.error ?? 'Login failed.');
        return;
      }
      await this.goAfterAuth();
    } finally {
      this.submitting.set(false);
    }
  }

  async submitRegister() {
    if (this.registerForm.invalid || this.submitting()) return;
    this.formError.set(null);
    this.submitting.set(true);
    try {
      const { email, displayName, password } = this.registerForm.getRawValue();
      const result = await this.auth.register({
        email: email.trim().toLocaleLowerCase(),
        displayname: displayName.trim(), // the API spells it in lowercase
        password,
      });
      if (!result.ok) {
        this.formError.set(result.error ?? 'Registration failed.');
        return;
      }
      await this.goAfterAuth();
    } finally {
      this.submitting.set(false);
    }
  }

  private goAfterAuth() {
    const url = this.route.snapshot.queryParamMap.get('returnUrl');
    const safe = url && url.startsWith('/') && !url.startsWith('//') ? url : '/home';
    return this.router.navigateByUrl(safe, { replaceUrl: true });
  }
}
