import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, firstValueFrom, map } from 'rxjs';

export interface User {
  id: number;
  email: string;
  displayname: string;
  role: 'user' | 'admin';
}

export interface RegisterData {
  email: string;
  displayname: string;
  password: string;
}

export interface AuthResult {
  ok: boolean;
  error?: string;
}

interface ApiError {
  error?: {
    message?: string;
    fields?: { field: string; message: string }[];
  };
}

const API = '/api';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly user = signal<User | null>(null);

  readonly currentUser = this.user.asReadonly();
  readonly isLoggedIn = computed(() => this.user() !== null);
  readonly isAdmin = computed(() => this.user()?.role === 'admin');

  /** Run at app startup. Also obtains the first CSRF cookie. */
  async restoreSession(): Promise<void> {
    try {
      this.user.set(await firstValueFrom(this.http.get<User>(`${API}/user`)));
    } catch {
      this.user.set(null);
    }
  }

  emailAvailable(email: string): Observable<boolean> {
    return this.http
      .get<{ available: boolean }>(`${API}/register/email-available`, { params: { email } })
      .pipe(map(res => res.available));
  }

  public async getUserById(id: number): Promise<User | undefined> {
    try {
      return await firstValueFrom(
        this.http.get<User>(`${API}/user/${id}`)
      );
    } catch {
      return undefined;
    }
  }

  async login(email: string, password: string): Promise<AuthResult> {
    try {
      const res = await firstValueFrom(
        this.http.post<{ user: User }>(`${API}/login`, { email, password }),
      );
      this.user.set(res.user);
      return { ok: true };
    } catch (err) {
      return { ok: false, error: this.messageFor(err, 'Login failed.') };
    }
  }

  async register(data: RegisterData): Promise<AuthResult> {
    try {
      this.user.set(await firstValueFrom(this.http.post<User>(`${API}/register`, data)));
      return { ok: true };
    } catch (err) {
      return { ok: false, error: this.messageFor(err, 'Registration failed.') };
    }
  }

  async logout(): Promise<AuthResult> {
    try {
      await firstValueFrom(this.http.post<void>(`${API}/logout`, null));
      this.user.set(null);
      return { ok: true };
    } catch (err) {
      // the server session may still be alive
      return { ok: false, error: this.messageFor(err, 'Logout failed.') };
    }
  }

  /** Forget the user locally, for when the server session has already ended. */
  clearSession(): void {
    this.user.set(null);
  }

  private messageFor(err: unknown, fallback: string): string {
    if (!(err instanceof HttpErrorResponse)) return fallback;
    if (err.status === 0) return 'Cannot reach the server. Check your connection.';
    if (err.status === 403) return 'Your session expired. Refresh the page and try again.';

    const body = (err.error as ApiError | null)?.error;
    if (body?.fields?.length) {
      return body.fields.map(f => `${f.field}: ${f.message}`).join('. ');
    }
    return body?.message ?? fallback;
  }
}