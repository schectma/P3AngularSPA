import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, effect, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, combineLatest, finalize, of, switchMap, tap } from 'rxjs';

import { ReviewRequest, ReviewResponse, ReviewUpdateRequest } from '../../../../core/models/review.model';
import { AuthService } from '../../../../core/services/auth-service';
import { ReviewApiService } from '../../../../core/services/review-api-service';
import { SellerApiService } from '../../../../core/services/seller-api-service';
import { Review } from '../review/review';

@Component({
  imports: [CommonModule, ReactiveFormsModule, Review],
  selector: 'app-reviews-container',
  styleUrl: './reviews-container.css',
  templateUrl: './reviews-container.html',
})
export class ReviewsContainer {
  private readonly auth = inject(AuthService);
  private readonly reviewApi = inject(ReviewApiService);
  private readonly sellerApi = inject(SellerApiService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);
  private readonly refreshCounter = signal(0);

  readonly sellerId = input.required<number>();
  readonly reviews = signal<ReviewResponse[]>([]);
  readonly averageRating = computed(() => {
    const reviews = this.reviews();
    return reviews.length
      ? reviews.reduce((total, review) => total + review.rating, 0) / reviews.length
      : null;
  });
  readonly averageRatingChange = output<number | null>();
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly formError = signal<string | null>(null);
  readonly submitting = signal(false);
  readonly deletingReviewId = signal<number | null>(null);
  readonly formOpen = signal(false);
  readonly editingReviewId = signal<number | null>(null);

  readonly currentUser = this.auth.currentUser;
  readonly myReview = computed(() => {
    const userId = this.currentUser()?.id;
    return userId === undefined
      ? undefined
      : this.reviews().find(review => review.authorId === userId);
  });
  readonly canWriteReview = computed(() => {
    const userId = this.currentUser()?.id;
    return userId !== undefined && userId !== this.sellerId();
  });

  readonly reviewForm = this.formBuilder.nonNullable.group({
     rating: [5, [Validators.required, Validators.min(1), Validators.max(5), Validators.pattern(/^[1-5]$/)]],
    comment: ['', [Validators.maxLength(1000)]],
  });

  constructor() {
    effect(() => {
      if (this.loading()) {
        return;
      }

      this.averageRatingChange.emit(this.loadError() ? null : this.averageRating());
    });

    combineLatest([toObservable(this.sellerId), toObservable(this.refreshCounter)])
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
          this.reviews.set([]);
          this.formOpen.set(false);
          this.editingReviewId.set(null);
        }),
        switchMap(([sellerId]) => this.sellerApi.getSellerReviews(sellerId).pipe(
          catchError((error: unknown) => {
            this.loadError.set(this.messageFor(error, 'Could not load seller reviews.'));
            return of(null);
          }),
        )),
        takeUntilDestroyed(),
      )
      .subscribe(reviews => {
        if (reviews) {
          this.reviews.set(reviews);
        }
        this.loading.set(false);
      });
  }

  openCreateForm(): void {
    if (!this.canWriteReview() || this.myReview()) {
      return;
    }
    this.startForm(null);
  }

  openEditForm(): void {
    const review = this.myReview();
    if (!this.canWriteReview() || !review) {
      return;
    }
    this.startForm(review);
  }

  closeForm(): void {
    if (this.submitting()) {
      return;
    }
    this.formOpen.set(false);
    this.editingReviewId.set(null);
    this.formError.set(null);
  }

  submitReview(): void {
    if (!this.canWriteReview() || this.reviewForm.invalid || this.submitting()) {
      this.reviewForm.markAllAsTouched();
      return;
    }

    const { rating, comment } = this.reviewForm.getRawValue();
    const normalizedComment = comment.trim();
    this.formError.set(null);
    this.submitting.set(true);

    const editingId = this.editingReviewId();
    if (editingId !== null) {
      const request: ReviewUpdateRequest = { rating, comment: normalizedComment };
      this.reviewApi.updateReview(editingId, request)
        .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.submitting.set(false)))
        .subscribe({
          next: updated => {
            this.replaceReview(updated);
            this.finishForm();
          },
          error: error => {
            this.submitting.set(false);
            this.formError.set(this.messageFor(error, 'Could not update your review.'));
          },
        });
      return;
    }

    const request: ReviewRequest = {
      rating,
      comment: normalizedComment || null,
    };
    this.reviewApi.createReview(this.sellerId(), request)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.submitting.set(false)))
      .subscribe({
        next: created => {
          this.reviews.update(reviews => [created, ...reviews]);
          this.finishForm();
        },
        error: error => {
          this.submitting.set(false);
          this.formError.set(this.messageFor(error, 'Could not create your review.'));
        },
      });
  }

  deleteReview(reviewId: number): void {
    const userId = this.currentUser()?.id;
    const review = this.reviews().find(item => item.reviewId === reviewId);
    if (userId === undefined || !review || review.authorId !== userId || this.deletingReviewId() !== null) {
      return;
    }

    this.formError.set(null);
    this.deletingReviewId.set(reviewId);
    this.reviewApi.deleteReview(reviewId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.reviews.update(reviews => reviews.filter(item => item.reviewId !== reviewId));
          this.deletingReviewId.set(null);
          this.formOpen.set(false);
          this.editingReviewId.set(null);
        },
        error: error => {
          this.deletingReviewId.set(null);
          this.formError.set(this.messageFor(error, 'Could not delete the review.'));
        },
      });
  }

  private startForm(review: ReviewResponse | null): void {
    this.formError.set(null);
    this.editingReviewId.set(review?.reviewId ?? null);
    this.reviewForm.setValue({
      rating: review?.rating ?? 5,
      comment: review?.comment ?? '',
    });
    this.formOpen.set(true);
  }

  private finishForm(): void {
    this.submitting.set(false);
    this.formOpen.set(false);
    this.editingReviewId.set(null);
    this.formError.set(null);
  }

  private replaceReview(updated: ReviewResponse): void {
    this.reviews.update(reviews =>
      reviews.map(review => review.reviewId === updated.reviewId ? updated : review),
    );
  }

  private messageFor(error: unknown, fallback: string): string {
    if (!(error instanceof HttpErrorResponse)) {
      return fallback;
    }
    const body = error.error as { error?: { message?: string } } | string | null;
    if (typeof body === 'string') {
      return body || fallback;
    }
    return body?.error?.message ?? fallback;
  }
}
