import { CommonModule } from '@angular/common';
import { Component, computed, effect, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { catchError, of, startWith } from 'rxjs';
import {
  ListingCondition,
  ListingFilters as ListingFiltersModel,
  SaleType,
} from '../../../../core/models/listing.model';
import { Product } from '../../../../core/models/product.model';
import { ListingApiService } from '../../../../core/services/listing-api-service';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-listing-filters',
  styleUrl: './listing-filters.css',
  templateUrl: './listing-filters.html',
})
export class ListingFilters {
  private readonly api = inject(ListingApiService);
  private readonly fb = inject(FormBuilder);

  readonly initialFilters = input<ListingFiltersModel>({});
  readonly filtersChange = output<ListingFiltersModel>();

  readonly categories = toSignal(
    this.api.getCategories().pipe(catchError(() => of([]))),
    { initialValue: [] }
  );

  readonly products = toSignal(
    this.api.getProducts().pipe(catchError(() => of([]))),
    { initialValue: [] }
  );

  readonly form = this.fb.group({
    query: [''],
    categoryId: [null as number | null],
    productId: [null as number | null],
    saleType: ['' as '' | SaleType],
    condition: ['' as '' | ListingCondition],
    minPrice: [null as number | null],
    maxPrice: [null as number | null],
  });

  private readonly selectedCategoryId = toSignal(
    this.form.controls.categoryId.valueChanges.pipe(
      startWith(this.form.controls.categoryId.value)
    ),
    { initialValue: this.form.controls.categoryId.value }
  );

  readonly filteredProducts = computed<Product[]>(() => {
    const categoryId = this.selectedCategoryId();
    const all = this.products();
    if (categoryId === null) {
      return all;
    }
    return all.filter((p) => p.category?.id === categoryId);
  });

  constructor() {
    effect(() => {
      const initial = this.initialFilters();
      this.form.patchValue(
        {
          query: initial.query ?? '',
          categoryId: initial.categoryId ?? null,
          productId: initial.productId ?? null,
          saleType: initial.saleType ?? '',
          condition: initial.condition ?? '',
          minPrice: initial.minPrice ?? null,
          maxPrice: initial.maxPrice ?? null,
        },
        { emitEvent: false }
      );
    });

    // Clear productId if it doesn't belong to the newly selected category
    this.form.controls.categoryId.valueChanges.subscribe((categoryId) => {
      const currentProductId = this.form.controls.productId.value;
      if (currentProductId !== null && categoryId !== null) {
        const stillMatches = this.products().some(
          (p) => p.id === currentProductId && p.category?.id === categoryId
        );
        if (!stillMatches) {
          this.form.controls.productId.setValue(null);
        }
      }
    });
  }

  onApply(): void {
    const v = this.form.getRawValue();
    const trimmedQuery = v.query?.trim() || undefined;

    const minPrice =
      v.minPrice !== null && v.minPrice !== undefined && Number.isFinite(Number(v.minPrice))
        ? Number(v.minPrice)
        : undefined;

    const maxPrice =
      v.maxPrice !== null && v.maxPrice !== undefined && Number.isFinite(Number(v.maxPrice))
        ? Number(v.maxPrice)
        : undefined;

    this.filtersChange.emit({
      query: trimmedQuery,
      categoryId: v.categoryId ?? undefined,
      productId: v.productId ?? undefined,
      saleType: v.saleType || undefined,
      condition: v.condition || undefined,
      minPrice,
      maxPrice,
    });
  }

  onReset(): void {
    this.form.reset({
      query: '',
      categoryId: null,
      productId: null,
      saleType: '',
      condition: '',
      minPrice: null,
      maxPrice: null,
    });
    this.filtersChange.emit({});
  }
}