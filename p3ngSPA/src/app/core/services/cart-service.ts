import { Service, computed, signal } from '@angular/core';

export interface CartItem {
  itemId: number;
  listingId: number;
  title: string;
  imageUrl?: string;
  price: number;
  quantity: number;
  stock: number;
}

// PLACEHOLDER DATA: remove once the cart API exists.
const SAMPLE_ITEMS: CartItem[] = [
  { itemId: 1, listingId: 101, title: 'Sample Handheld Console', price: 89.99, quantity: 1, stock: 3 },
  { itemId: 2, listingId: 102, title: 'Sample Game Cartridge', price: 24.5, quantity: 2, stock: 5 },
];

@Service()
export class CartService {
  private readonly state = signal<CartItem[]>(SAMPLE_ITEMS);

  readonly items = this.state.asReadonly();

  /** Summed in cents to avoid floating point drift. */
  readonly subtotal = computed(
    () => this.state().reduce((sum, i) => sum + Math.round(i.price * 100) * i.quantity, 0) / 100,
  );

  // TODO: load with GET /api/cart

  setQuantity(itemId: number, quantity: number): void {
    // TODO: PATCH /api/cart/items/{itemId}
    this.state.update(items =>
      items.map(i =>
        i.itemId === itemId ? { ...i, quantity: Math.min(Math.max(quantity, 1), i.stock) } : i,
      ),
    );
  }

  remove(itemId: number): void {
    // TODO: DELETE /api/cart/items/{itemId}
    this.state.update(items => items.filter(i => i.itemId !== itemId));
  }
}
