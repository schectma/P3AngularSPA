import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ReviewRequest, ReviewResponse, ReviewUpdateRequest } from '../models/review.model';

const API_BASE_URL = '/api';

@Injectable({ providedIn: 'root' })
export class ReviewApiService {
  private readonly http = inject(HttpClient);

  getMyReviews(): Observable<ReviewResponse[]> {
    return this.http.get<ReviewResponse[]>(`${API_BASE_URL}/reviews`);
  }

  createReview(sellerId: number, request: ReviewRequest): Observable<ReviewResponse> {
    return this.http.post<ReviewResponse>(`${API_BASE_URL}/reviews/seller/${sellerId}`, request);
  }

  updateReview(reviewId: number, request: ReviewUpdateRequest): Observable<ReviewResponse> {
    return this.http.patch<ReviewResponse>(`${API_BASE_URL}/reviews/${reviewId}`, request);
  }

  deleteReview(reviewId: number): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/reviews/${reviewId}`);
  }
}
