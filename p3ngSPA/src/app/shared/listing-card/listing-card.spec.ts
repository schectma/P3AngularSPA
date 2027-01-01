import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { ListingSummary } from '../../core/models/listing.model';
import { ListingApiService } from '../../core/services/listing-api-service';
import { ListingCard } from './listing-card';

describe('ListingCard', () => {
  let component: ListingCard;
  let fixture: ComponentFixture<ListingCard>;

  const listing: ListingSummary = {
    id: 7,
    name: 'Used camera',
    condition: 'open_box',
    price: 12.5,
    productName: 'Camera',
    imageUrl: '/uploads/camera.png',
    saleType: 'auction',
    stockQuantity: 2,
    isActive: true,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListingCard],
      providers: [
        {
          provide: ListingApiService,
          useValue: { resolveAssetUrl: (path: string | null) => `http://localhost:8080${path}` },
        },
        provideRouter([]),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ListingCard);
    fixture.componentRef.setInput('listing', listing);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('renders listing details and auction price', () => {
    const element: HTMLElement = fixture.nativeElement;

    expect(element.textContent).toContain('Camera · open box');
    expect(element.textContent).toContain('Used camera');
    expect(element.textContent).toContain('Auction');
    expect(element.textContent).toContain('Current Bid');
    expect(element.textContent).toContain('$12.50');
  });

  it('resolves the image URL and links to the listing detail', () => {
    const element: HTMLElement = fixture.nativeElement;
    const image = element.querySelector('img');
    const link = element.querySelector('a');

    expect(image?.getAttribute('src')).toBe('http://localhost:8080/uploads/camera.png');
    expect(link?.getAttribute('href')).toBe('/listings/7');
  });
});
