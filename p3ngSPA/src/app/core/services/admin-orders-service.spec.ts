import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';

import { AdminOrdersService } from './admin-orders-service';

describe('AdminOrdersService', () => {
  let service: AdminOrdersService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });

    service = TestBed.inject(AdminOrdersService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should request admin orders', () => {
    const mockResponse = {
      orders: [
        {
          orderId: 1,
          buyerId: 10,
          sellerIds: [20],
          status: 'paid',
          total: 49.99,
          createdAt: '2027-01-02T12:00:00Z',
          items: [],
        },
      ],
    };

    let result: unknown;

    service.getOrders().subscribe(response => {
      result = response;
    });

    const request = httpMock.expectOne('/api/admin/orders');

    expect(request.request.method).toBe('GET');

    request.flush(mockResponse);

    expect(result).toEqual(mockResponse);
  });

  it('should return an empty orders collection', () => {
    let result: unknown;

    service.getOrders().subscribe(response => {
      result = response;
    });

    const request = httpMock.expectOne('/api/admin/orders');

    request.flush({ orders: [] });

    expect(result).toEqual({ orders: [] });
  });

  it('should propagate HTTP errors', () => {
    let errorStatus: number | undefined;

    service.getOrders().subscribe({
      error: error => {
        errorStatus = error.status;
      },
    });

    const request = httpMock.expectOne('/api/admin/orders');

    request.flush(
      { message: 'Internal server error' },
      {
        status: 500,
        statusText: 'Internal Server Error',
      }
    );

    expect(errorStatus).toBe(500);
  });
});