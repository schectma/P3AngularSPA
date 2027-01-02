import { computed, signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingApiService } from '../../core/services/listing-api-service';
import { AuthService, User } from '../../core/services/auth-service';
import { ReviewApiService } from '../../core/services/review-api-service';
import { SellerApiService } from '../../core/services/seller-api-service';
import { ListingDetail as ListingDetailData } from '../../core/models/listing.model';
import { ListingDetail } from './listing-detail';
import { FavoriteApiService } from '../../core/services/favorite-api-service';

describe('ListingDetail', () => {
  let component: ListingDetail;
  let fixture: ComponentFixture<ListingDetail>;
  let listingApi: {
    getListing: ReturnType<typeof vi.fn>;
    resolveAssetUrl: ReturnType<typeof vi.fn>;
    deleteListing: ReturnType<typeof vi.fn>;
    placeBid: ReturnType<typeof vi.fn>;
  };
  const sellerApi = { getSellerReviews: vi.fn(() => of([])) };
  const reviewApi = {
    createReview: vi.fn(),
    updateReview: vi.fn(),
    deleteReview: vi.fn(),
  };
  let authUser: WritableSignal<User | null>;
  let router: Router;

  const listing: ListingDetailData = {
    id: 7,
    product: { id: 3, name: 'Camera', category: { id: 2, name: 'Electronics' } },
    seller: { id: 9, displayName: 'Seller' },
    name: 'Used camera',
    description: 'A camera in good condition.',
    price: 12.5,
    stockQuantity: 1,
    imageUrl: null,
    condition: 'used',
    saleType: 'auction',
    auctionEndsAt: null,
    active: true,
  };

  const favoritesApi = {
    getFavorites: vi.fn(() => of({ favorites: [] })),
    addFavorite: vi.fn(() => of({
      listingId: 12,
      title: 'Game Boy',
      currentPrice: 49.99
    })),
    removeFavorite: vi.fn(() => of(undefined))
  };

  beforeEach(async () => {
    authUser = signal<User | null>({
      id: 10,
      email: 'buyer@example.com',
      displayname: 'Buyer',
      role: 'user',
    });
    listingApi = {
      getListing: vi.fn(() => of(listing)),
      resolveAssetUrl: vi.fn((path: string | null | undefined) => path),
      deleteListing: vi.fn(() => of(undefined)),
      placeBid: vi.fn(() => of(listing)),
    };

    await TestBed.configureTestingModule({
      imports: [ListingDetail],
      providers: [
        { provide: ListingApiService, useValue: listingApi },
        { provide: SellerApiService, useValue: sellerApi },
        { provide: ReviewApiService, useValue: reviewApi },
        {
          provide: AuthService,
          useValue: {
            currentUser: authUser.asReadonly(),
            isLoggedIn: computed(() => authUser() !== null),
          },
        },
        {
          provide: FavoriteApiService,
          useValue: favoritesApi
        },
        provideRouter([]),
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(ListingDetail);
    fixture.componentRef.setInput('id', 7);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('loads and displays the requested listing', () => {
    expect(listingApi.getListing).toHaveBeenCalledWith(7);
    expect(component.listing()).toEqual(listing);
    expect(fixture.nativeElement.querySelector('h1').textContent).toContain('Used camera');
  });

  it('shows an error and skips the API call for an invalid listing ID', async () => {
    listingApi.getListing.mockClear();
    fixture.componentRef.setInput('id', 'not-a-number');
    fixture.detectChanges();
    await fixture.whenStable();

    expect(listingApi.getListing).not.toHaveBeenCalled();
    expect(component.errorMessage()).toBe('Invalid listing ID.');
  });

  it('opens and closes the bid panel for an active auction', () => {
    component.toggleBidPanel();
    expect(component.bidPanelOpen()).toBe(true);

    component.toggleBidPanel();
    expect(component.bidPanelOpen()).toBe(false);
  });

  it('identifies the seller and exposes owner controls', () => {
    authUser.set({
      id: 9,
      email: 'seller@example.com',
      displayname: 'Seller',
      role: 'user',
    });

    expect(component.isOwner()).toBe(true);
    expect(component.canInteractAsBuyer()).toBe(false);
  });

  it('adds and removes the listing from favorites for a buyer', () => {
    component.onAddToFavorite();
    expect(component.isFavorite()).toBe(true);

    component.onAddToFavorite();
    expect(component.isFavorite()).toBe(false);
  });

  it('deletes an owned listing and navigates to listings', () => {
    authUser.set({
      id: 9,
      email: 'seller@example.com',
      displayname: 'Seller',
      role: 'user',
    });

    component.onDeleteListing();

    expect(listingApi.deleteListing).toHaveBeenCalledWith(7);
    expect(router.navigate).toHaveBeenCalledWith(['/listings']);
  });
});
