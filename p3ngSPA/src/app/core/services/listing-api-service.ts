import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

import { Category, CategoryRequest } from '../models/category.model';
import { BidRequest, ListingDetail, ListingFilters, ListingRequest, ListingSummary, SpringPage } from '../models/listing.model';
import { Product, ProductRequest } from '../models/product.model';

const API_BASE_URL = 'http://localhost:8080/api';

@Service()
export class ListingApiService {
  private readonly http = inject(HttpClient);

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${API_BASE_URL}/categories`);
  }

  getCategory(id: number): Observable<Category> {
    return this.http.get<Category>(`${API_BASE_URL}/categories/${id}`);
  }

  createCategory(request: CategoryRequest): Observable<Category> {
    return this.http.post<Category>(`${API_BASE_URL}/categories`, request);
  }

  updateCategory(id: number, request: CategoryRequest): Observable<Category> {
    return this.http.patch<Category>(`${API_BASE_URL}/categories/${id}`, request);
  }

  deleteCategory(id: number): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/categories/${id}`);
  }

  getProducts(): Observable<Product[]> {
    return this.http.get<Product[]>(`${API_BASE_URL}/products`);
  }

  getProduct(id: number): Observable<Product> {
    return this.http.get<Product>(`${API_BASE_URL}/products/${id}`);
  }

  createProduct(request: ProductRequest): Observable<Product> {
    const params = new HttpParams().set('categoryId', request.categoryId);
    return this.http.post<Product>(`${API_BASE_URL}/products`, request, { params });
  }

  updateProduct(id: number, request: ProductRequest): Observable<Product> {
    return this.http.patch<Product>(`${API_BASE_URL}/products/${id}`, request);
  }

  deleteProduct(id: number): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/products/${id}`);
  }

  getListings(filters: ListingFilters = {}): Observable<SpringPage<ListingSummary>> {
    let params = new HttpParams();
    const { sort, ...otherFilters } = filters;

    for (const [key, value] of Object.entries(otherFilters)) {
      if (value !== undefined && value !== null) {
        params = params.set(key, value);
      }
    }

    if (sort) {
      for (const order of Array.isArray(sort) ? sort : [sort]) {
        params = params.append('sort', order);
      }
    }

    return this.http.get<SpringPage<ListingSummary>>(`${API_BASE_URL}/listings`, { params });
  }

  getListing(id: number): Observable<ListingDetail> {
    return this.http.get<ListingDetail>(`${API_BASE_URL}/listings/${id}`);
  }

  createListing(request: ListingRequest, sellerId: number): Observable<ListingSummary> {
    const params = new HttpParams().set('sellerId', sellerId);
    return this.http.post<ListingSummary>(`${API_BASE_URL}/listings`, request, { params });
  }

  replaceListing(id: number, request: ListingRequest): Observable<ListingSummary> {
    return this.http.put<ListingSummary>(`${API_BASE_URL}/listings/${id}`, request);
  }

  deleteListing(id: number): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/listings/${id}`);
  }

  placeBid(id: number, request: BidRequest): Observable<ListingSummary> {
    return this.http.post<ListingSummary>(`${API_BASE_URL}/listings/${id}/bids`, request);
  }

  uploadListingImage(file: File): Observable<{ imageUrl: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ imageUrl: string }>(`${API_BASE_URL}/listings/upload`, formData);
  }

  resolveAssetUrl(path: string | null | undefined): string | null {
    const trimmed = path?.trim();
    if (!trimmed) {
      return null;
    }
    if (/^(https?:\/\/|blob:|data:)/i.test(trimmed)) {
      return trimmed;
    }
    return `${API_BASE_URL}${trimmed.startsWith('/') ? '' : '/'}${trimmed}`;
  }
}
