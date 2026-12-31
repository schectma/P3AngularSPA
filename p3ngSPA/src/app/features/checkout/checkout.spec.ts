import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { CartService } from '../../core/services/cart-service';
import { Checkout } from './checkout';

const VALID = {
  cardNum: '4111 1111 1111 1111', expDate: '12/30', securityNum: '123',
  name: 'Ann', line1: '1 Main St', city: 'Town', state: '', postalCode: '12345', country: 'US',
};

describe('Checkout', () => {
  const service = {
    items: signal([]), subtotal: signal(0), busy: signal(false), error: signal(null),
    load: vi.fn(), checkout: vi.fn(),
  };
  let component: any; // allows access to protected members

  beforeEach(() => {
    vi.resetAllMocks();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: CartService, useValue: service }],
    });
    component = TestBed.createComponent(Checkout).componentInstance;
  });

  it('does not order while the form is invalid', async () => {
    await component.placeOrder();
    expect(service.checkout).not.toHaveBeenCalled();
  });

  it('records the order and clears the form, sending no card data', async () => {
    service.checkout.mockResolvedValue({ orderId: 5, total: 40 });
    component.form.setValue(VALID);
    await component.placeOrder();

    expect(service.checkout).toHaveBeenCalledWith();
    expect(component.placed()).toEqual({ orderId: 5, total: 40 });
    expect(component.form.getRawValue().cardNum).toBe('');
  });

  it('keeps the form when the order fails', async () => {
    service.checkout.mockResolvedValue(null);
    component.form.setValue(VALID);
    await component.placeOrder();

    expect(component.placed()).toBeNull();
    expect(component.form.getRawValue().name).toBe('Ann');
  });
});
