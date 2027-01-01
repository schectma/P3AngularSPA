import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ListingSummary, SpringPage } from '../models/listing.model';
import { ReviewResponse } from '../models/review.model';
import { SellerApiService } from './seller-api-service';

describe('SellerApiService', () => {
  let service: SellerApiService;
  let httpTestingController: HttpTestingController;

  const review: ReviewResponse = {
    reviewId: 12,
    authorId: 7,
    reviewerName: 'Reviewer',
    sellerId: 4,
    rating: 5,
    comment: 'Great seller',
    createdAt: '2026-12-30T12:00:00Z',
  };

  const listing: ListingSummary = {
    id: 33,
    name: 'Used book',
    condition: 'used',
    price: 12.5,
    productName: 'Novel',
    imageUrl: null,
    saleType: 'fixed',
    stockQuantity: 2,
    isActive: true,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(SellerApiService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it("gets a seller's reviews", () => {
    service.getSellerReviews(4).subscribe(reviews => expect(reviews).toEqual([review]));

    const request = httpTestingController.expectOne('/api/sellers/4/reviews');
    expect(request.request.method).toBe('GET');
    request.flush([review]);
  });

  it('gets paginated seller listings and forwards pageable options', () => {
    const result: SpringPage<ListingSummary> = {
      content: [listing],
      number: 1,
      size: 10,
      totalElements: 11,
      totalPages: 2,
      numberOfElements: 1,
      first: false,
      last: true,
      empty: false,
    };

    service.getSellerListings(4, { page: 1, size: 10, sort: ['id,desc', 'name,asc'] })
      .subscribe(page => expect(page).toEqual(result));

    const request = httpTestingController.expectOne(
      request => request.url === '/api/sellers/4/listings',
    );
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('page')).toBe('1');
    expect(request.request.params.get('size')).toBe('10');
    expect(request.request.params.getAll('sort')).toEqual(['id,desc', 'name,asc']);
    request.flush(result);
  });
});
