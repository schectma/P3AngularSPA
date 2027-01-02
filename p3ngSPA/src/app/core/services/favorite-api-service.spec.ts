import { TestBed } from '@angular/core/testing';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';

import { FavoriteApiService } from './favorite-api-service';

describe('FavoriteApiService', () => {
  let service: FavoriteApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });

    service = TestBed.inject(FavoriteApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('gets favorites', () => {
    const response = {
      favorites: [
        { listingId: 12, title: 'Game Boy', currentPrice: 49.99 }
      ]
    };

    service.getFavorites().subscribe(result => {
      expect(result).toEqual(response);
    });

    const request = http.expectOne('/api/favorites');

    expect(request.request.method).toBe('GET');
    request.flush(response);
  });

  it('adds a favorite', () => {
    service.addFavorite(12).subscribe();

    const request = http.expectOne('/api/favorites');

    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ listingId: 12 });

    request.flush({
      listingId: 12,
      title: 'Game Boy',
      currentPrice: 49.99
    });
  });

  it('removes a favorite', () => {
    service.removeFavorite(12).subscribe();

    const request = http.expectOne('/api/favorites/12');

    expect(request.request.method).toBe('DELETE');
    request.flush(null);
  });
});