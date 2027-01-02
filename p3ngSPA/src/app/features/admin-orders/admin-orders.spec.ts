import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { vi } from 'vitest';

import { AdminOrders } from './admin-orders';
import {
  AdminOrdersService,
  AdminOrdersResponse,
} from '../../core/services/admin-orders-service';

describe('AdminOrders', () => {
  let fixture: ComponentFixture<AdminOrders>;
  let response$: Subject<AdminOrdersResponse>;

  const serviceMock = {
    getOrders: vi.fn(),
  };

  beforeEach(async () => {
    response$ = new Subject<AdminOrdersResponse>();

    serviceMock.getOrders.mockReset();
    serviceMock.getOrders.mockReturnValue(response$.asObservable());

    await TestBed.configureTestingModule({
      imports: [AdminOrders],
      providers: [
        {
          provide: AdminOrdersService,
          useValue: serviceMock,
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminOrders);
  });

  it('creates the component', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('displays loading state while waiting for orders', () => {
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('Loading orders...');

    expect(serviceMock.getOrders).toHaveBeenCalledOnce();
  });

  it('displays returned orders', () => {
    fixture.detectChanges();

    response$.next({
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
    });

    fixture.detectChanges();

    const rows = fixture.nativeElement.querySelectorAll('tbody tr');

    expect(rows.length).toBe(1);
    expect(rows[0].textContent).toContain('49.99');
  });

  it('displays the empty state after a successful empty response', () => {
    fixture.detectChanges();

    response$.next({ orders: [] });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('No orders to display.');

    expect(fixture.nativeElement.textContent)
      .not.toContain('Loading orders...');
  });

  it('displays an error when retrieval fails', () => {
    fixture.detectChanges();

    response$.error(new Error('Request failed'));

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('Unable to load orders.');

    expect(fixture.nativeElement.textContent)
      .not.toContain('No orders to display.');
  });
});