import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, isActive, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingApiService } from '../../core/services/listing-api-service';
import { Listings } from './listings';

describe('Listings', () => {
  let component: Listings;
  let fixture: ComponentFixture<Listings>;
  let listingsApi: {
    getListings: ReturnType<typeof vi.fn>;
    getCategories: ReturnType<typeof vi.fn>;
    getProducts: ReturnType<typeof vi.fn>;
    resolveAssetUrl: ReturnType<typeof vi.fn>;
  };

  const page = {
    content: [
      {
        id: 7,
        name: 'Used camera',
        condition: 'used' as const,
        price: 12.5,
        productName: 'Camera',
        imageUrl: null,
        saleType: 'fixed' as const,
      },
    ],
    number: 0,
    size: 20,
    totalElements: 1,
    totalPages: 2,
    numberOfElements: 1,
    first: true,
    last: false,
    empty: false,
  };

  beforeEach(async () => {
    listingsApi = {
      getListings: vi.fn(() => of(page)),
      getCategories: vi.fn(() => of([])),
      getProducts: vi.fn(() => of([])),
      resolveAssetUrl: vi.fn(() => null),
    };

    await TestBed.configureTestingModule({
      imports: [Listings],
      providers: [
        { provide: ListingApiService, useValue: listingsApi },
        provideRouter([]),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Listings);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('loads and renders the first page of listings', () => {
    expect(listingsApi.getListings).toHaveBeenCalledWith({ page: 0, size: 20, isActive: true});
    expect(component.items()).toEqual(page.content);
    expect(fixture.nativeElement.textContent).toContain('Used camera');
    expect(fixture.nativeElement.textContent).toContain('1 total listings');
  });

  it('applies filters and resets pagination to the first page', async () => {
    component.goToPage(1);
    component.onFiltersChange({ categoryId: 2, condition: 'used' });
    await fixture.whenStable();

    expect(component.filters()).toEqual({ categoryId: 2, condition: 'used', page: 0, size: 20, isActive: true});
    expect(listingsApi.getListings).toHaveBeenLastCalledWith({
      categoryId: 2,
      condition: 'used',
      page: 0,
      size: 20,
      isActive: true,
    });
  });

  it('ignores page indexes outside the available range', () => {
    const currentFilters = component.filters();

    component.goToPage(-1);
    component.goToPage(2);

    expect(component.filters()).toEqual(currentFilters);
  });
});

describe('Listings with a search query parameter', () => {
  it('initializes the search filter and requests matching listings', async () => {
    const listingsApi = {
      getListings: vi.fn(() =>
        of({
          content: [],
          number: 0,
          size: 20,
          totalElements: 0,
          totalPages: 0,
          numberOfElements: 0,
          first: true,
          last: true,
          empty: true,
        })
      ),
      getCategories: vi.fn(() => of([])),
      getProducts: vi.fn(() => of([])),
      resolveAssetUrl: vi.fn(() => null),
    };

    await TestBed.configureTestingModule({
      imports: [Listings],
      providers: [
        { provide: ListingApiService, useValue: listingsApi },
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { queryParamMap: convertToParamMap({ 'search-query': '  camera  ' }) },
          },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(Listings);
    fixture.detectChanges();
    await fixture.whenStable();
    const searchInput = fixture.nativeElement.querySelector('#searchQuery') as HTMLInputElement;

    expect(listingsApi.getListings).toHaveBeenCalledWith({
      query: 'camera',
      page: 0,
      size: 20,
      isActive: true,
    });
    expect(searchInput.value).toBe('camera');
  });
});
