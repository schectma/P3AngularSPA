import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { CartItem, CartService } from '../../core/services/cart-service';
import { Cart } from './cart';

describe('Cart', () => {
  const items = signal<CartItem[]>([]);
  const service = { items, subtotal: signal(0), busy: signal(false), error: signal(null), load: vi.fn() };

  async function render() {
    TestBed.configureTestingModule({
      
      providers: [
        provideRouter([]),
        { provide: CartService,
          useValue: {
            items: () => []
          } 
        },
      ],
    });
    const fixture = TestBed.createComponent(Cart);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('loads the cart and shows the empty message', async () => {
    items.set([]);
    const page = await render();
    expect(service.load).toHaveBeenCalled();
    expect(page.textContent).toContain('Your cart is empty');
  });

  it('lists the items with a link to checkout', async () => {
    items.set([{ itemId: 1, listingId: 7, title: 'Game Boy', price: 40, quantity: 1, stock: 3 }]);
    const page = await render();
    expect(page.textContent).toContain('Game Boy');
    expect(page.querySelector('a[href="/checkout"]')).not.toBeNull();
  });
});
