import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject, Injector } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

const ACCESS_TOKEN_KEY = 'token';

function isPublicAuthUrl(url: string): boolean {
  return (
    url.includes('/api/auth/login') ||
    url.includes('/api/auth/register') ||
    url.includes('/api/auth/refresh') ||
    url.includes('/api/auth/logout')
  );
}

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const injector = inject(Injector);
  const router = inject(Router);

  const token = localStorage.getItem(ACCESS_TOKEN_KEY);
  const shouldAttachToken = token && !isPublicAuthUrl(req.url);
  const authReq = shouldAttachToken
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((error: HttpErrorResponse) => {
      const isRefreshRequest = req.url.includes('/api/auth/refresh');

      const isAuthFailure = error.status === 401 || error.status === 403;
      if (!isAuthFailure || isPublicAuthUrl(req.url) || isRefreshRequest) {
        return throwError(() => error);
      }

      const authService = injector.get(AuthService);

      return authService.refreshTokens().pipe(
        switchMap(() => {
          const newToken = localStorage.getItem(ACCESS_TOKEN_KEY);
          if (!newToken) {
            return throwError(() => error);
          }

          const retryReq = req.clone({
            setHeaders: { Authorization: `Bearer ${newToken}` },
          });
          return next(retryReq);
        }),
        catchError((refreshError) => {
          authService.clearTokens();
          router.navigate(['/login']);
          return throwError(() => refreshError);
        }),
      );
    }),
  );
};
