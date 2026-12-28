import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth-service';

/** Logs the UI out when the server session has expired. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err: unknown) => {
      // 401 for wrong password or logged-out users
      const expected = req.url === '/api/login' || req.url === '/api/user';
      if (err instanceof HttpErrorResponse && err.status === 401 && !expected) {
        auth.clearSession();
        router.navigate(['/auth'], { queryParams: { returnUrl: router.url } });
      }
      return throwError(() => err);
    }),
  );
};
