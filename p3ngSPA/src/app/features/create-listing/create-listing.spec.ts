import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { ListingApiService } from '../../core/services/listing-api-service';
import { ListingSummary } from '../../core/models/listing.model';
import { CreateListing } from './create-listing';

describe('CreateListing', () => {
  let component: CreateListing;
  let fixture: ComponentFixture<CreateListing>;
  let listingApi: {
    getProducts: ReturnType<typeof vi.fn>;
    createListing: ReturnType<typeof vi.fn>;
    uploadListingImage: ReturnType<typeof vi.fn>;
  };
  let router: { navigate: ReturnType<typeof vi.fn> };

  const products = [
    { id: 1, name: 'Camera', category: { id: 2, name: 'Electronics' } },
  ];
  const createdListing: ListingSummary = {
    id: 10,
    name: 'Used camera',
    condition: 'used',
    price: 12.5,
    productName: 'Camera',
    imageUrl: null,
    saleType: 'fixed',
  };

  beforeEach(async () => {
    listingApi = {
      getProducts: vi.fn(() => of(products)),
      createListing: vi.fn(() => of(createdListing)),
      uploadListingImage: vi.fn(() => of({ imageUrl: '/uploads/camera.png' })),
    };
    router = { navigate: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [CreateListing],
      providers: [
        { provide: ListingApiService, useValue: listingApi },
        { provide: Router, useValue: router },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateListing);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('loads products for the listing form', () => {
    expect(component).toBeTruthy();
    expect(component.products()).toEqual(products);
  });

  it('requires an end time when auction sale type is selected', () => {
    component.form.controls.saleType.setValue('auction');

    expect(component.isAuction()).toBe(true);
    expect(component.form.controls.auctionEndsAt.hasError('required')).toBe(true);
  });

  it('does not submit an invalid form', () => {
    component.onSubmit();

    expect(listingApi.createListing).not.toHaveBeenCalled();
    expect(component.form.touched).toBe(true);
  });

  it('submits normalized form values and emits the created listing', () => {
    fixture.componentRef.setInput('sellerId', 9);
    component.form.setValue({
      productId: 1,
      name: '  Used camera  ',
      description: '   ',
      price: 12.5,
      stockQuantity: 2,
      imageUrl: '   ',
      condition: 'used',
      saleType: 'fixed',
      auctionEndsAt: '',
    });
    let emittedListing: ListingSummary | undefined;
    component.listingCreated.subscribe((listing) => (emittedListing = listing));

    component.onSubmit();

    expect(listingApi.createListing).toHaveBeenCalledWith(
      {
        productId: 1,
        name: 'Used camera',
        description: null,
        price: 12.5,
        stockQuantity: 2,
        imageUrl: null,
        condition: 'used',
        saleType: 'fixed',
        auctionEndsAt: null,
      },
      9
    );
    expect(emittedListing).toEqual(createdListing);
    expect(component.submitting()).toBe(false);
  });
});
