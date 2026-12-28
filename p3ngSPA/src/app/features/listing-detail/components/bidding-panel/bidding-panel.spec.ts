import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingApiService } from '../../../../core/services/listing-api-service';
import { ListingSummary } from '../../../../core/models/listing.model';
import { BiddingPanel } from './bidding-panel';

describe('BiddingPanel', () => {
  let component: BiddingPanel;
  let fixture: ComponentFixture<BiddingPanel>;
  let listingApi: { placeBid: ReturnType<typeof vi.fn> };

  const updatedListing: ListingSummary = {
    id: 7,
    name: 'Used camera',
    condition: 'used',
    price: 12.5,
    productName: 'Camera',
    imageUrl: null,
    saleType: 'auction',
  };

  beforeEach(async () => {
    listingApi = {
      placeBid: vi.fn(() => of(updatedListing)),
    };

    await TestBed.configureTestingModule({
      imports: [BiddingPanel],
      providers: [{ provide: ListingApiService, useValue: listingApi }],
    }).compileComponents();

    fixture = TestBed.createComponent(BiddingPanel);
    fixture.componentRef.setInput('listingId', 7);
    fixture.componentRef.setInput('currentPrice', 10);
    fixture.componentRef.setInput('currentUserId', 45);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('creates with the next minimum bid displayed', () => {
    expect(component).toBeTruthy();
    expect(component.minimumNextBid()).toBe(10.01);
    expect(fixture.nativeElement.textContent).toContain('Min $10.01');
  });

  it('rejects a bid that is not higher than the current price', () => {
    component.bidForm.controls.price.setValue(10);
    component.onSubmit();

    expect(listingApi.placeBid).not.toHaveBeenCalled();
    expect(component.errorMessage()).toBe('Bid must be higher than $10.00.');
  });

  it('submits a valid bid and emits the updated listing', () => {
    component.bidForm.controls.price.setValue(12.5);
    let emittedListing: ListingSummary | undefined;
    component.bidPlaced.subscribe((result) => (emittedListing = result));

    component.onSubmit();

    expect(listingApi.placeBid).toHaveBeenCalledWith(7, { userId: 45, amount: 12.5 });
    expect(emittedListing).toEqual(updatedListing);
    expect(component.submitting()).toBe(false);
  });
});
