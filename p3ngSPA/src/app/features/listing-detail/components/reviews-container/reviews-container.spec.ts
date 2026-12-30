import { computed, signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';

import { ReviewResponse } from '../../../../core/models/review.model';
import { AuthService, User } from '../../../../core/services/auth-service';
import { ReviewApiService } from '../../../../core/services/review-api-service';
import { SellerApiService } from '../../../../core/services/seller-api-service';
import { ReviewsContainer } from './reviews-container';

describe('ReviewsContainer', () => {
  let fixture: ComponentFixture<ReviewsContainer>;
  let authUser: WritableSignal<User | null>;
  let sellerApi: { getSellerReviews: ReturnType<typeof vi.fn> };
  let reviewApi: {
    createReview: ReturnType<typeof vi.fn>;
    updateReview: ReturnType<typeof vi.fn>;
    deleteReview: ReturnType<typeof vi.fn>;
  };

  const sellerReview: ReviewResponse = {
    reviewId: 12,
    authorId: 7,
    reviewerName: 'Reviewer',
    sellerId: 4,
    rating: 5,
    comment: 'Great seller',
    createdAt: '2026-12-30T12:00:00Z',
  };

  beforeEach(async () => {
    authUser = signal<User | null>(null);
    sellerApi = { getSellerReviews: vi.fn() };
    reviewApi = {
      createReview: vi.fn(),
      updateReview: vi.fn(),
      deleteReview: vi.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [ReviewsContainer],
      providers: [
        { provide: SellerApiService, useValue: sellerApi },
        { provide: ReviewApiService, useValue: reviewApi },
        {
          provide: AuthService,
          useValue: {
            currentUser: authUser.asReadonly(),
            isLoggedIn: computed(() => authUser() !== null),
          },
        },
      ],
    }).compileComponents();

    sellerApi.getSellerReviews.mockReset().mockReturnValue(of([]));
    reviewApi.createReview.mockReset();
    reviewApi.updateReview.mockReset();
    reviewApi.deleteReview.mockReset();

    fixture = TestBed.createComponent(ReviewsContainer);
    fixture.componentRef.setInput('sellerId', 4);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  });

  it('loads and displays seller reviews to a logged-out user without write controls', () => {
    sellerApi.getSellerReviews.mockReturnValue(of([sellerReview]));
    fixture.componentRef.setInput('sellerId', 5);
    fixture.detectChanges();

    expect(sellerApi.getSellerReviews).toHaveBeenCalledWith(5);
    expect(fixture.nativeElement.textContent).toContain('Great seller');
    expect(fixture.nativeElement.textContent).not.toContain('Write a Review');
    expect(fixture.nativeElement.querySelector('app-review button')).toBeNull();
  });

  it('emits the average seller rating', async () => {
    const averages: (number | null)[] = [];
    sellerApi.getSellerReviews.mockReturnValue(of([
      sellerReview,
      { ...sellerReview, reviewId: 13, authorId: 8, rating: 3 },
    ]));
    fixture.componentInstance.averageRatingChange.subscribe(average => averages.push(average));
    fixture.componentRef.setInput('sellerId', 5);
    fixture.detectChanges();
    await fixture.whenStable();

    expect(averages.at(-1)).toBe(4);
  });

  it('allows a logged-in non-seller to create a review', async () => {
    authUser.set({
      id: 8,
      email: 'buyer@example.com',
      displayname: 'Buyer',
      role: 'user',
    });
    reviewApi.createReview.mockReturnValue(
      of({ ...sellerReview, reviewId: 13, authorId: 8, comment: 'Nice seller' }),
    );
    fixture.detectChanges();

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    buttons.find(button => button.textContent?.includes('Write a Review'))?.click();
    fixture.detectChanges();

    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    expect(form).not.toBeNull();
    fixture.componentInstance.reviewForm.setValue({ rating: 4, comment: 'Nice seller' });
    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
    await fixture.whenStable();

    expect(reviewApi.createReview).toHaveBeenCalledWith(4, { rating: 4, comment: 'Nice seller' });
    expect(fixture.nativeElement.textContent).toContain('Nice seller');
  });

  it('offers editing instead of creating and submits edits for the current user review', async () => {
    authUser.set({
      id: 7,
      email: 'reviewer@example.com',
      displayname: 'Reviewer',
      role: 'user',
    });
    const updated = { ...sellerReview, comment: 'Updated review' };
    sellerApi.getSellerReviews.mockReturnValue(of([sellerReview]));
    fixture.componentRef.setInput('sellerId', 5);
    reviewApi.updateReview.mockReturnValue(of(updated));
    fixture.detectChanges();

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    buttons.find(button => button.textContent?.includes('Edit Review'))?.click();
    fixture.detectChanges();

    fixture.componentInstance.reviewForm.setValue({ rating: 5, comment: 'Updated review' });
    (fixture.nativeElement.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    fixture.detectChanges();
    await fixture.whenStable();

    expect(reviewApi.updateReview).toHaveBeenCalledWith(12, {
      rating: 5,
      comment: 'Updated review',
    });
    expect(fixture.nativeElement.textContent).toContain('Updated review');
    expect(reviewApi.createReview).not.toHaveBeenCalled();
  });

  it('does not let a seller write or edit reviews for themselves', () => {
    authUser.set({
      id: 5,
      email: 'seller@example.com',
      displayname: 'Seller',
      role: 'user',
    });
    sellerApi.getSellerReviews.mockReturnValue(of([{ ...sellerReview, authorId: 5, sellerId: 5 }]));
    fixture.componentRef.setInput('sellerId', 5);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Write a Review');
    expect(fixture.nativeElement.textContent).not.toContain('Edit Review');
  });

  it('allows the review author to delete their review', async () => {
    authUser.set({
      id: 7,
      email: 'reviewer@example.com',
      displayname: 'Reviewer',
      role: 'user',
    });
    sellerApi.getSellerReviews.mockReturnValue(of([sellerReview]));
    reviewApi.deleteReview.mockReturnValue(of(undefined));
    fixture.componentRef.setInput('sellerId', 5);
    fixture.detectChanges();

    const deleteButton = fixture.nativeElement.querySelector('app-review button') as HTMLButtonElement;
    expect(deleteButton).not.toBeNull();
    deleteButton.click();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(reviewApi.deleteReview).toHaveBeenCalledWith(12);
    expect(fixture.nativeElement.textContent).not.toContain('Great seller');
  });

  it('shows a load error instead of offering a duplicate review when review loading fails', () => {
    authUser.set({
      id: 8,
      email: 'buyer@example.com',
      displayname: 'Buyer',
      role: 'user',
    });
    sellerApi.getSellerReviews.mockReturnValue(throwError(() => new Error('offline')));
    fixture.componentRef.setInput('sellerId', 5);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent)
      .toContain('Could not load seller reviews.');
    expect(fixture.nativeElement.textContent).not.toContain('Write a Review');
  });
});
