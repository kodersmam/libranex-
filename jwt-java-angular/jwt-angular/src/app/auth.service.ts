import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, finalize, of, shareReplay, tap, throwError } from 'rxjs';

export type UserRole = 'USER' | 'ADMIN' | 'SUPER_USER';

export interface UserProfile {
  id: number;
  username: string;
  role: string;
}

export interface RegisterResponse {
  message: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface ApiErrorResponse {
  error?: string;
  message?: string;
  username?: string;
}

const ACCESS_TOKEN_KEY = 'token';
const REFRESH_TOKEN_KEY = 'refreshToken';

export function getApiErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const body = error.error as ApiErrorResponse | string | null;

  if (body && typeof body === 'object' && body.message) {
    return body.message;
  }

  if (typeof body === 'string' && body.trim()) {
    return body;
  }

  return fallback;
}

export function isUserAlreadyExistsError(error: unknown): boolean {
  if (!(error instanceof HttpErrorResponse)) {
    return false;
  }

  const body = error.error as ApiErrorResponse | null;
  return error.status === 409 || body?.error === 'USER_ALREADY_EXISTS';
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private apiUrl = '/api/auth';
  private apiBaseUrl = '/api';
  private refreshRequest$: Observable<TokenResponse> | null = null;

  private http = inject(HttpClient);

  register(username: string, password: string, role: UserRole): Observable<RegisterResponse> {
    return this.http.post<RegisterResponse>(`${this.apiUrl}/register`, { username, password, role });
  }

  login(username: string, password: string): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${this.apiUrl}/login`, { username, password }).pipe(
      tap((res) => this.storeTokens(res)),
    );
  }

  refreshTokens(): Observable<TokenResponse> {
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) {
      return throwError(() => new Error('Brak refresh tokena'));
    }

    if (this.refreshRequest$) {
      return this.refreshRequest$;
    }

    this.refreshRequest$ = this.http
      .post<TokenResponse>(`${this.apiUrl}/refresh`, { refreshToken })
      .pipe(
        tap((res) => this.storeTokens(res)),
        finalize(() => {
          this.refreshRequest$ = null;
        }),
        shareReplay(1),
      );

    return this.refreshRequest$;
  }

  getProfile(): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.apiUrl}/me`);
  }

  getProtectedMessage(): Observable<string> {
    return this.http.get(`${this.apiBaseUrl}/hello`, { responseType: 'text' });
  }

  logout(): Observable<unknown> {
    const refreshToken = this.getRefreshToken();
    this.clearTokens();

    if (!refreshToken) {
      return of(null);
    }

    return this.http.post(`${this.apiUrl}/logout`, { refreshToken });
  }

  storeTokens(tokens: TokenResponse) {
    if (!tokens?.accessToken || !tokens?.refreshToken) {
      throw new Error('Brak tokenów w odpowiedzi serwera');
    }
    localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
  }

  clearTokens() {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  }

  getToken() {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  }

  getRefreshToken() {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  }

  isLoggedIn(): boolean {
    return !!this.getToken() || !!this.getRefreshToken();
  }
}
