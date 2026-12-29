import { CommonModule } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, combineLatest, of, switchMap, tap } from 'rxjs';

import { ListingApiService } from '../../core/services/listing-api-service';
import type {
  ListingDetail as ListingDetailData,
  ListingSummary,
} from '../../core/models/listing.model';
import { BiddingPanel } from './components/bidding-panel/bidding-panel';
import { AuthService } from '../../core/services/auth-service';

@Component({
  imports: [CommonModule, RouterLink, BiddingPanel],
  selector: 'app-listing-detail',
  styleUrl: './listing-detail.css',
  templateUrl: './listing-detail.html',
})
export class ListingDetail {
  private readonly api = inject(ListingApiService);
  private readonly auth = inject(AuthService)

  readonly id = input.required<string | number>();
  readonly isAdmin = this.auth.isAdmin;

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  private readonly refreshCounter = signal(0);

  readonly bidPanelOpen = signal(false);
  readonly bidSuccess = signal<string | null>(null);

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

  readonly placeholderRating = signal<{ score: number | null; count: number }>({
    score: null,
    count: 0,
  });

  readonly resolvedImageUrl = computed(() =>
    this.api.resolveAssetUrl(this.listing()?.imageUrl)
  );

  readonly isAuction = computed(() => this.listing()?.saleType === 'auction');

  readonly formattedCondition = computed(() => {
    const condition = this.listing()?.condition;
    if (!condition) {
      return '';
    }
    return condition.replace('_', ' ');
  });

  readonly isFavorite = signal(false);

  toggleBidPanel(): void {
    const item = this.listing();
    if (!item || !item.active || !this.isAuction()) {
      return;
    }
    this.bidSuccess.set(null);
    this.bidPanelOpen.update((open) => !open);
  }

  onBidPlaced(updatedSummary: ListingSummary): void {
    this.bidSuccess.set(`Bid of $${updatedSummary.price.toFixed(2)} placed!`);
    this.bidPanelOpen.set(false);
    this.refreshCounter.update((n) => n + 1);
  }

  onAddToFavorite(): void {
    const current = this.listing();
    if (!current) {
      return;
    }
    this.isFavorite.update((fav) => !fav);
    //will include api call once that is implemented
  }

  onAddToCart(): void {
    const current = this.listing();
    if (!current || !current.active || current.stockQuantity < 1) {
      return;
    }
    //will include api call once that is implemented
  }
}