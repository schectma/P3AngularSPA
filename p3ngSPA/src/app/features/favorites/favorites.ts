import { CurrencyPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { Favorite } from '../../core/models/favorite.model';
import { FavoriteApiService } from '../../core/services/favorite-api-service';

@Component({
  selector: 'app-favorites',
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './favorites.html'
})
export class Favorites implements OnInit {
  private readonly api = inject(FavoriteApiService);

  readonly favorites = signal<Favorite[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly removingId = signal<number | null>(null);

  ngOnInit(): void {
    void this.loadFavorites();
  }

  async loadFavorites(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);

    try {
      const response = await firstValueFrom(this.api.getFavorites());
      this.favorites.set(response.favorites);
    } catch {
      this.error.set('Could not load favorites.');
    } finally {
      this.loading.set(false);
    }
  }

  async removeFavorite(listingId: number): Promise<void> {
    if (this.removingId() !== null) return;

    this.removingId.set(listingId);
    this.error.set(null);

    try {
      await firstValueFrom(this.api.removeFavorite(listingId));

      this.favorites.update(items =>
        items.filter(item => item.listingId !== listingId)
      );
    } catch {
      this.error.set('Could not remove favorite.');
    } finally {
      this.removingId.set(null);
    }
  }
}