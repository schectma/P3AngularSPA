import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth-service';
import { CartItem, CartService } from './cart-service';

const ITEM: CartItem = { itemId: 1, listingId: 7, title: 'Game Boy', price: 40, quantity: 2, stock: 3 };

describe('CartService', () => {
  const user = signal<{ id: number } | null>({ id: 1 });
  let service: CartService;
  let http: HttpTestingController;

  beforeEach(() => {
    user.set({ id: 1 });
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { currentUser: user } },
      ],
    });
    service = TestBed.inject(CartService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  async function load() {
    const done = service.load();
    http.expectOne('/api/cart').flush({ cartId: 1, items: [ITEM] });
    await done;
  }

  it('loads the cart and totals it', async () => {
    await load();
    expect(service.items()).toEqual([ITEM]);
    expect(service.subtotal()).toBe(80);
  });

  it('never asks for more than the stock', async () => {
    const done = service.setQuantity(ITEM, 10);
    const req = http.expectOne('/api/cart/items/1');
    expect(req.request.body).toEqual({ quantity: 3 });
    req.flush({ cartId: 1, items: [] });
    await done;
  });

  it('removes an item', async () => {
    await load();
    const done = service.remove(1);
    http.expectOne('/api/cart/items/1').flush(null, { status: 204, statusText: 'No Content' });
    await done;
    expect(service.items()).toEqual([]);
  });

  it('keeps the cart and shows the server message when checkout fails', async () => {
    await load();
    const done = service.checkout();
    http.expectOne('/api/orders/checkout').flush(
      { error: { message: 'Not enough stock' } },
      { status: 409, statusText: 'Conflict' },
    );
    expect(await done).toBeNull();
    expect(service.error()).toBe('Not enough stock');
    expect(service.items()).toHaveLength(1);
  });

  it('empties the cart when the user changes', async () => {
    await load();
    user.set(null);
    expect(service.items()).toEqual([]);
  });
});
