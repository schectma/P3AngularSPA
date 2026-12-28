import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ListingApiService } from './listing-api-service';

describe('ListingApiService', () => {
  let service: ListingApiService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ListingApiService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('requests categories under the backend context path', () => {
    service.getCategories().subscribe();

    const request = httpTestingController.expectOne('http://localhost:8080/api/categories');
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });
});
