import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AdminOrders } from './admin-orders';

describe('AdminOrders', () => {
  let fixture: ComponentFixture<AdminOrders>;
  let component: AdminOrders;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminOrders],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminOrders);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display an empty-state message', () => {
    fixture.detectChanges();
    const message = fixture.nativeElement.querySelector('p');

    expect(message.textContent).toContain('No orders to display.');
  });

  it('should display orders in a table', () => {
    component.orders = [
      {
        orderId: 1,
        buyerId: 10,
        status: 'paid',
        total: 49.99,
        createdAt: '2026-12-30T12:00:00Z',
      },
    ];

    fixture.detectChanges();

    const rows = fixture.nativeElement.querySelectorAll('tbody tr');

    console.log(component.orders);

    expect(rows.length).    toBe(1);
    expect(rows[0].textContent).toContain('49.99');
    expect(rows[0].textContent).toContain('paid');
  });
});