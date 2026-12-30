import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ListingFilters, ListingSummary, SpringPage } from '../models/listing.model';
import { ReviewResponse } from '../models/review.model';

const API_BASE_URL = '/api';

type SellerListingsOptions = Pick<ListingFilters, 'page' | 'size' | 'sort'>;

@Injectable({ providedIn: 'root' })
export class SellerApiService {
  private readonly http = inject(HttpClient);

  getSellerReviews(sellerId: number): Observable<ReviewResponse[]> {
    return this.http.get<ReviewResponse[]>(`${API_BASE_URL}/sellers/${sellerId}/reviews`);
  }

  getSellerListings(
    sellerId: number,
    options: SellerListingsOptions = {},
  ): Observable<SpringPage<ListingSummary>> {
    let params = new HttpParams();
    if (options.page !== undefined) {
      params = params.set('page', options.page);
    }
    if (options.size !== undefined) {
      params = params.set('size', options.size);
    }
    if (options.sort) {
      for (const order of Array.isArray(options.sort) ? options.sort : [options.sort]) {
        params = params.append('sort', order);
      }
    }

    return this.http.get<SpringPage<ListingSummary>>(
      `${API_BASE_URL}/sellers/${sellerId}/listings`,
      { params },
    );
  }
}
