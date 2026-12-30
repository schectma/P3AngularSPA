import { signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { BehaviorSubject, of } from 'rxjs';
import { vi } from 'vitest';

import { AuthService, User } from '../../core/services/auth-service';
import { ListingApiService } from '../../core/services/listing-api-service';
import { ListingDetail, ListingSummary } from '../../core/models/listing.model';
import { CreateListing } from './create-listing';

describe('CreateListing', () => {
  let component: CreateListing;
  let fixture: ComponentFixture<CreateListing>;
  let listingApi: {
    getProducts: ReturnType<typeof vi.fn>;
    getListing: ReturnType<typeof vi.fn>;
    createListing: ReturnType<typeof vi.fn>;
    replaceListing: ReturnType<typeof vi.fn>;
    uploadListingImage: ReturnType<typeof vi.fn>;
    resolveAssetUrl: ReturnType<typeof vi.fn>;
  };
  let authUser: WritableSignal<User | null>;
  let router: { navigate: ReturnType<typeof vi.fn> };
  let queryParams: BehaviorSubject<ReturnType<typeof convertToParamMap>>;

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
    stockQuantity: 2,
    isActive: true,
  };
  const listingToEdit: ListingDetail = {
    id: 10,
    product: products[0],
    seller: { id: 9, displayName: 'Seller Name' },
    name: 'Edit camera',
    description: 'Existing description',
    price: 20,
    stockQuantity: 3,
    imageUrl: '/uploads/edit.png',
    condition: 'open_box',
    saleType: 'fixed',
    auctionEndsAt: null,
    active: true,
  };

  beforeEach(async () => {
    queryParams = new BehaviorSubject(convertToParamMap({}));
    listingApi = {
      getProducts: vi.fn(() => of(products)),
      getListing: vi.fn(() => of(listingToEdit)),
      createListing: vi.fn(() => of(createdListing)),
      replaceListing: vi.fn(() => of(createdListing)),
      uploadListingImage: vi.fn(() => of({ imageUrl: '/uploads/camera.png' })),
      resolveAssetUrl: vi.fn((path: string | null | undefined) => path),
    };
    authUser = signal<User | null>({
      id: 9,
      email: 'seller@example.com',
      displayname: 'Seller Name',
      role: 'user',
    });
    router = { navigate: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [CreateListing],
      providers: [
        { provide: AuthService, useValue: { currentUser: authUser.asReadonly() } },
        { provide: ListingApiService, useValue: listingApi },
        { provide: Router, useValue: router },
        {
          provide: ActivatedRoute,
          useValue: {
            queryParamMap: queryParams.asObservable(),
            snapshot: { queryParamMap: convertToParamMap({}) },
          },
        },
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

  it('displays the authenticated seller name', () => {
    expect(component.sellerName()).toBe('Seller Name');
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

  it('submits normalized form values and navigates to the created listing', () => {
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
      }
    );
    expect(router.navigate).toHaveBeenCalledWith(['/listings', createdListing.id]);
    expect(component.submitting()).toBe(false);
  });

  it('loads an owned listing for editing', async () => {
    queryParams.next(convertToParamMap({ edit: '10' }));
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component.isEditMode()).toBe(true);
    expect(listingApi.getListing).toHaveBeenCalledWith(10);
    expect(component.form.controls.name.value).toBe('Edit camera');
    expect(component.form.controls.productId.value).toBe(1);
  });

  it('rejects editing a listing created by a different seller', async () => {
    listingApi.getListing.mockReturnValue(of({
      ...listingToEdit,
      seller: { id: 99, displayName: 'Different Seller' },
    }));
    queryParams.next(convertToParamMap({ edit: '10' }));
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(component.errorMessage()).toBe('You can only edit listings you created.');
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent)
      .toContain('You can only edit listings you created.');
    expect(component.form.controls.name.value).toBe('');
    expect(listingApi.replaceListing).not.toHaveBeenCalled();
  });

  it('updates a listing instead of creating one in edit mode', async () => {
    queryParams.next(convertToParamMap({ edit: '10' }));
    fixture.detectChanges();
    await fixture.whenStable();

    component.form.controls.name.setValue('Updated camera');
    component.onSubmit();

    expect(listingApi.replaceListing).toHaveBeenCalledWith(
      10,
      expect.objectContaining({
        name: 'Updated camera',
        productId: 1,
        saleType: 'fixed',
        auctionEndsAt: null,
      })
    );
    expect(listingApi.createListing).not.toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/listings', createdListing.id]);
  });

  it('rejects a non-image upload', () => {
    const input = document.createElement('input');
    input.type = 'file';
    const file = new File(['text'], 'notes.txt', { type: 'text/plain' });
    Object.defineProperty(input, 'files', { value: [file] });

    component.onFileSelected({ target: input } as unknown as Event);

    expect(component.selectedFile()).toBeNull();
    expect(component.errorMessage()).toBe('Please select a valid image file (PNG, JPG, WEBP, etc.).');
  });

  it('returns to the listing when canceling edit mode', async () => {
    queryParams.next(convertToParamMap({ edit: '10' }));
    fixture.detectChanges();
    await fixture.whenStable();

    component.onCancel();

    expect(router.navigate).toHaveBeenCalledWith(['/listings', 10]);
  });
});
