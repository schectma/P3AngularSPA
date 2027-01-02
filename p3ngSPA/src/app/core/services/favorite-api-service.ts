import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { Favorite, FavoritesResponse } from '../models/favorite.model';

@Injectable({ providedIn: 'root' })
export class FavoriteApiService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/favorites';

  getFavorites(): Observable<FavoritesResponse> {
    return this.http.get<FavoritesResponse>(this.url);
  }

  addFavorite(listingId: number): Observable<Favorite> {
    return this.http.post<Favorite>(this.url, { listingId });
  }

  removeFavorite(listingId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${listingId}`);
  }
}