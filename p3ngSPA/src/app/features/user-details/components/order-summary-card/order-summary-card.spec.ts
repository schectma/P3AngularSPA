import { ComponentFixture, TestBed } from '@angular/core/testing';
import { OrderSummaryCard, OrderSummary } from './order-summary-card';

describe('OrderSummaryCard', () => {
  let component: OrderSummaryCard;
  let fixture: ComponentFixture<OrderSummaryCard>;

  const mockOrder: OrderSummary = {
    orderId: 1,
    buyerId: 10,
    status: 'paid',
    total: 99.99,
    createdAt: '2026-01-01T12:00:00Z',
    items: [],
    sellerIds: [],
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OrderSummaryCard],
    }).compileComponents();

    fixture = TestBed.createComponent(OrderSummaryCard);

    fixture.componentRef.setInput('order', mockOrder);
    fixture.componentRef.setInput('viewerId', 10);

    component = fixture.componentInstance;

    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});