import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ReviewApiService } from './review-api-service';
import { ReviewRequest, ReviewResponse, ReviewUpdateRequest } from '../models/review.model';

describe('ReviewApiService', () => {
  let service: ReviewApiService;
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

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReviewApiService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('gets reviews for the authenticated user', () => {
    service.getMyReviews().subscribe(reviews => expect(reviews).toEqual([review]));

    const request = httpTestingController.expectOne('/api/reviews');
    expect(request.request.method).toBe('GET');
    request.flush([review]);
  });

  it('creates a review for a seller', () => {
    const body: ReviewRequest = { rating: 5, comment: 'Great seller' };

    service.createReview(4, body).subscribe(result => expect(result).toEqual(review));

    const request = httpTestingController.expectOne('/api/reviews/seller/4');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush(review);
  });

  it('patches a review', () => {
    const body: ReviewUpdateRequest = { comment: 'Updated comment' };

    service.updateReview(12, body).subscribe(result => expect(result).toEqual(review));

    const request = httpTestingController.expectOne('/api/reviews/12');
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual(body);
    request.flush(review);
  });

  it('deletes a review', () => {
    service.deleteReview(12).subscribe();

    const request = httpTestingController.expectOne('/api/reviews/12');
    expect(request.request.method).toBe('DELETE');
    request.flush(null);
  });
});
