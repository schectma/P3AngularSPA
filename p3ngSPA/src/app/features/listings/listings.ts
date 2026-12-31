import { Component, computed, inject, signal } from '@angular/core';
import { ListingApiService } from '../../core/services/listing-api-service';
import { ListingFilters as ListingFiltersModel, ListingSummary, SpringPage } from '../../core/models/listing.model';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap, map, startWith, catchError, of, finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ListingFilters } from './components/listing-filters/listing-filters';
import { ListingCard } from '../../shared/listing-card/listing-card';
import { AuthService } from '../../core/services/auth-service';

@Component({
  imports: [CommonModule, RouterLink, ListingFilters, ListingCard],
  selector: 'app-listings',
  styleUrl: './listings.css',
  templateUrl: './listings.html',
})
export class Listings {
  private readonly api = inject(ListingApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly initialQuery = this.route.snapshot.queryParamMap.get('search-query')?.trim();
  
  readonly isLoggedIn = this.auth.isLoggedIn;

  readonly filters = signal<ListingFiltersModel>({
    ...(this.initialQuery ? { query: this.initialQuery } : {}),
    page: 0,
    size: 20,
    isActive: true,
  });

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  private readonly page = toSignal(
    toObservable(this.filters).pipe(
      switchMap((currentFilters) => {
        this.loading.set(true);
        this.errorMessage.set(null);

        return this.api.getListings(currentFilters).pipe(
          finalize(() => this.loading.set(false)),
          catchError((err) => {
            this.errorMessage.set(err?.error ?? 'Could not load listings.');
            return of(null);
          })
        );
      })
    ),
    { initialValue: null }
  );

  readonly items = computed(() => this.page()?.content ?? [])
  readonly currentPage = computed(() => this.page()?.number ?? 0);
  readonly totalPages = computed(() => this.page()?.totalPages ?? 0);
  readonly totalElements = computed(() => this.page()?.totalElements ?? 0);
  readonly isFirst = computed(() => this.page()?.first ?? true);
  readonly isLast = computed(() => this.page()?.last ?? true);

  onFiltersChange(next: ListingFiltersModel): void {
    this.filters.update((prev) => ({
      ...next,
      page: 0,
      size: prev.size ?? 20,
      isActive: true,
    }));
  }

  goToPage(pageIndex: number): void {
    console.log(this.page());
    if (pageIndex < 0 || (this.totalPages() > 0 && pageIndex >= this.totalPages())) {
      return;
    }
    this.filters.update((prev) => ({ ...prev, page: pageIndex }));
  }
}
