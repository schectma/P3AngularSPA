import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingApiService } from '../../core/services/listing-api-service';
import { ListingDetail as ListingDetailData } from '../../core/models/listing.model';
import { ListingDetail } from './listing-detail';

describe('ListingDetail', () => {
  let component: ListingDetail;
  let fixture: ComponentFixture<ListingDetail>;
  let listingApi: {
    getListing: ReturnType<typeof vi.fn>;
    resolveAssetUrl: ReturnType<typeof vi.fn>;
  };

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

  beforeEach(async () => {
    listingApi = {
      getListing: vi.fn(() => of(listing)),
      resolveAssetUrl: vi.fn((path: string | null | undefined) => path),
    };

    await TestBed.configureTestingModule({
      imports: [ListingDetail],
      providers: [
        { provide: ListingApiService, useValue: listingApi },
        provideRouter([]),
      ],
    }).compileComponents();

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
});
