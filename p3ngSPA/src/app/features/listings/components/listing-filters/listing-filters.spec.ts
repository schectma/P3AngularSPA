import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingFilters as ListingFiltersModel } from '../../../../core/models/listing.model';
import { ListingApiService } from '../../../../core/services/listing-api-service';
import { ListingFilters } from './listing-filters';

describe('ListingFilters', () => {
  let component: ListingFilters;
  let fixture: ComponentFixture<ListingFilters>;
  let filtersApi: {
    getCategories: ReturnType<typeof vi.fn>;
    getProducts: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    filtersApi = {
      getCategories: vi.fn(() =>
        of([
          { id: 1, name: 'Books' },
          { id: 2, name: 'Electronics' },
        ])
      ),
      getProducts: vi.fn(() =>
        of([
          { id: 3, name: 'Camera', category: { id: 2, name: 'Electronics' } },
          { id: 4, name: 'Novel', category: { id: 1, name: 'Books' } },
        ])
      ),
    };

    await TestBed.configureTestingModule({
      imports: [ListingFilters],
      providers: [{ provide: ListingApiService, useValue: filtersApi }],
    }).compileComponents();

    fixture = TestBed.createComponent(ListingFilters);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('filters available products by selected category', () => {
    component.form.controls.categoryId.setValue(2);

    expect(component.filteredProducts().map((product) => product.id)).toEqual([3]);
  });

  it('emits normalized filter values when applied', () => {
    component.form.setValue({
      query: '  camera  ',
      categoryId: 2,
      productId: 3,
      saleType: 'auction',
      condition: 'open_box',
      minPrice: 10,
      maxPrice: 25,
    });
    let emittedFilters: ListingFiltersModel | undefined;
    component.filtersChange.subscribe((filters) => (emittedFilters = filters));

    component.onApply();

    expect(emittedFilters).toEqual({
      query: 'camera',
      categoryId: 2,
      productId: 3,
      saleType: 'auction',
      condition: 'open_box',
      minPrice: 10,
      maxPrice: 25,
    });
  });

  it('resets all filter controls and emits an empty filter object', () => {
    component.form.controls.condition.setValue('used');
    let emittedFilters: ListingFiltersModel | undefined;
    component.filtersChange.subscribe((filters) => (emittedFilters = filters));

    component.onReset();

    expect(component.form.getRawValue()).toEqual({
      query: '',
      categoryId: null,
      productId: null,
      saleType: '',
      condition: '',
      minPrice: null,
      maxPrice: null,
    });
    expect(emittedFilters).toEqual({});
  });
});
