import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { catchError, combineLatest, finalize, of, switchMap, tap } from 'rxjs';
import { CartService } from '../../core/services/cart-service';

import { ListingApiService } from '../../core/services/listing-api-service';
import type {
  ListingDetail as ListingDetailData,
  BidResponse,
} from '../../core/models/listing.model';
import { BiddingPanel } from './components/bidding-panel/bidding-panel';
import { ReviewsContainer } from './components/reviews-container/reviews-container';
import { AuthService } from '../../core/services/auth-service';

import { firstValueFrom } from 'rxjs';
import { FavoriteApiService } from '../../core/services/favorite-api-service';

@Component({
  imports: [CommonModule, RouterLink, BiddingPanel, ReviewsContainer],
  selector: 'app-listing-detail',
  styleUrl: './listing-detail.css',
  templateUrl: './listing-detail.html',
})
export class ListingDetail {
  private readonly api = inject(ListingApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly cart = inject(CartService);
  private readonly favoritesApi = inject(FavoriteApiService);

  readonly id = input.required<string | number>();
  readonly isAdmin = this.auth.isAdmin;

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  private readonly refreshCounter = signal(0);

  readonly bidPanelOpen = signal(false);
  readonly bidSuccess = signal<string | null>(null);

  readonly deleting = signal(false);
  readonly deleteError = signal<string | null>(null);

  readonly isFavorite = signal(false);
  readonly favoriteBusy = signal(false);
  readonly favoriteError = signal<string | null>(null);

  readonly listing = toSignal<ListingDetailData | null>(
    combineLatest([toObservable(this.id), toObservable(this.refreshCounter)]).pipe(
      tap(() => {
        this.loading.set(true);
        this.errorMessage.set(null);
      }),
      switchMap(([rawId]) => {
        const numericId = Number(rawId);
        if (!Number.isFinite(numericId) || numericId <= 0) {
          this.loading.set(false);
          this.errorMessage.set('Invalid listing ID.');
          return of(null);
        }

        return this.api.getListing(numericId).pipe(
          tap(() => this.loading.set(false)),
          catchError((err) => {
            this.loading.set(false);
            this.errorMessage.set(
              err?.error ?? 'Could not load this listing.'
            );
            return of(null);
          })
        );
      })
    ),
    { initialValue: null }
  );

  readonly isLoggedIn = this.auth.isLoggedIn;

  readonly isOwner = computed(() => {
    const user = this.auth.currentUser();
    const item = this.listing();
    if (!user || !item) {
      return false;
    }
    return user.id === item.seller.id;
  });

  readonly canInteractAsBuyer = computed(
    () => this.isLoggedIn() && !!this.listing() && !this.isOwner()
  );

  readonly placeholderRating = signal<number | null>(null);

  onAverageRatingChange(averageRating: number | null): void {
    this.placeholderRating.set(averageRating);
  }

  readonly resolvedImageUrl = computed(() =>
    this.api.resolveAssetUrl(this.listing()?.imageUrl)
  );

  readonly isAuction = computed(() => this.listing()?.saleType === 'auction');
  readonly listingActive = computed(() => this.listing()?.active === true);

  readonly formattedCondition = computed(() => {
    const condition = this.listing()?.condition;
    if (!condition) {
      return '';
    }
    return condition.replace('_', ' ');
  });

  constructor() {
    effect(() => {
      if (!this.isLoggedIn() || this.isOwner()) {
        this.bidPanelOpen.set(false);
        this.bidSuccess.set(null);
        this.isFavorite.set(false);
        return;
      }
      if (this.listing()) {
        void this.loadFavoriteStatus();
      }
    });
  }

  toggleBidPanel(): void {
    const item = this.listing();
    if (!this.isLoggedIn() || !item || this.isOwner() || !item.active || !this.isAuction()) {
      return;
    }
    this.bidSuccess.set(null);
    this.bidPanelOpen.update((open) => !open);
  }

  onBidPlaced(savedBid: BidResponse): void {
    this.bidSuccess.set(`Bid of $${savedBid.amount.toFixed(2)} placed!`);
    this.bidPanelOpen.set(false);
    this.refreshCounter.update((n) => n + 1);
  }

  onDeleteListing(): void {
    const item = this.listing();
    if (!this.isLoggedIn() || !item || !this.isOwner() || this.deleting()) {
      return;
    }

    this.deleteError.set(null);
    this.deleting.set(true);

    this.api
      .deleteListing(item.id)
      .pipe(finalize(() => this.deleting.set(false)))
      .subscribe({
        next: () => {
          void this.router.navigate(['/listings']);
        },
        error: (err) => {
          this.deleteError.set(
            err?.error?.error?.message ??
              (typeof err?.error === 'string' ? err.error : 'Could not delete this listing.')
          );
        },
      });
  }

  onAddToFavorite(): void {
    const current = this.listing();
    if (!this.isLoggedIn() || !current || this.isOwner()) {
      return;
    }
    this.isFavorite.update((fav) => !fav);
    //will include api call once that is implemented
  }

  onAddToCart(): void {
    const current = this.listing();
    if (!this.isLoggedIn() || !current || this.isOwner() || !current.active || current.stockQuantity < 1) {
      return;
    }
    this.cart.add(current.id, 1)
  }

  async loadFavoriteStatus(): Promise<void> {
    if (!this.isLoggedIn()) return;

    const listing = this.listing();
    if (!listing) return;

    try {
      const response = await firstValueFrom(
        this.favoritesApi.getFavorites()
      );

      this.isFavorite.set(
        response.favorites.some(
          favorite => favorite.listingId === listing.id
        )
      );
    } catch {
      this.favoriteError.set('Could not check favorite status.');
    }
  }

  async toggleFavorite(): Promise<void> {
    const listing = this.listing();

    if (!listing || !this.isLoggedIn() || this.favoriteBusy()) return;

    this.favoriteBusy.set(true);
    this.favoriteError.set(null);

    try {
      if (this.isFavorite()) {
        await firstValueFrom(
          this.favoritesApi.removeFavorite(listing.id)
        );

        this.isFavorite.set(false);
      } else {
        await firstValueFrom(
          this.favoritesApi.addFavorite(listing.id)
        );

        this.isFavorite.set(true);
      }
    } catch {
      this.favoriteError.set('Could not update favorite.');
    } finally {
      this.favoriteBusy.set(false);
    }
  }
}