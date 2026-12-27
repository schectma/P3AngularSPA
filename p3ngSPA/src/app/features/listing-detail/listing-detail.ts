import { Component, computed, inject, input, output, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { map, tap, switchMap, of, catchError } from 'rxjs';
import { ListingApiService } from '../../core/services/listing-api-service';
import type { ListingDetail as ListingDetailData } from '../../core/models/listing.model';
import { CommonModule } from '@angular/common';

@Component({
  imports: [CommonModule, RouterLink],
  selector: 'app-listing-detail',
  styleUrl: './listing-detail.css',
  templateUrl: './listing-detail.html',
})
export class ListingDetail {
  private readonly api = inject(ListingApiService);

  readonly id = input.required<string | number>();

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly listing = toSignal<ListingDetailData | null>(
    toObservable(this.id).pipe(
      tap(() => {
        this.loading.set(true);
        this.errorMessage.set(null);
      }),
      switchMap((rawId) => {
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
              err?.error?.message ?? 'Could not load this listing.'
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

  onAddToFavorite(): void {
    const current = this.listing();
    if (!current) {
      return;
    }
    this.isFavorite.update((fav) => !fav);
    //will add api call once it is implemented
  }

  onAddToCart(): void {
    const current = this.listing();
    if (!current || !current.active || current.stockQuantity < 1) {
      return;
    }
    //will add api call once it is implemented
  }
}