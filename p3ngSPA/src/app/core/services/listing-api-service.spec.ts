import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { ListingApiService } from './listing-api-service';

describe('ListingApiService', () => {
  let service: ListingApiService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient()],
    });
    service = TestBed.inject(ListingApiService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
