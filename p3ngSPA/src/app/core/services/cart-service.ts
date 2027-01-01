import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Service, computed, inject, linkedSignal, signal } from '@angular/core';
import { Observable, firstValueFrom } from 'rxjs';
import { AuthService } from './auth-service';

export interface CartItem {
  itemId: number;
  listingId: number;
  title: string;
  imageUrl?: string | null;
  price: number;
  quantity: number;
  stock: number;
}

interface CartResponse {
  cartId: number;
  items: CartItem[];
}

export interface PlacedOrder {
  orderId: number;
  total: number;
}

const API = '/api';

@Service()
export class CartService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly userId = computed(() => this.auth.currentUser()?.id);

  /** Empties itself when a different user logs in, or on logout. */
  private readonly state = linkedSignal({
    source: this.userId,
    computation: (): CartItem[] => [],
  });

  readonly items = this.state.asReadonly();
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly isLoggedIn = this.auth.isLoggedIn;

  /** Summed in cents to avoid floating point drift. */
  readonly subtotal = computed(
    () => this.state().reduce((sum, i) => sum + Math.round(i.price * 100) * i.quantity, 0) / 100,
  );

  load() {
    return this.update(this.http.get<CartResponse>(`${API}/cart`));
  }

  add(listingId: number, quantity = 1) {
    return this.update(
      this.http.post<CartResponse>(`${API}/cart/items`, { listingId, quantity }),
    );
  }

  setQuantity(item: CartItem, quantity: number) {
    const clamped = Math.max(Math.min(quantity, item.stock), 1);
    return this.update(
      this.http.patch<CartResponse>(`${API}/cart/items/${item.itemId}`, { quantity: clamped }),
    );
  }

  remove(itemId: number) {
    return this.run(async () => {
      await firstValueFrom(this.http.delete<void>(`${API}/cart/items/${itemId}`));
      this.state.update(items => items.filter(i => i.itemId !== itemId));
    });
  }

  /** Returns the new order, or null if it failed (see error). */
  async checkout(): Promise<PlacedOrder | null> {
    let order: PlacedOrder | null = null;
    await this.run(async () => {
      order = await firstValueFrom(
        this.http.post<PlacedOrder>(`${API}/orders/checkout`, null),
      );
      this.state.set([]);
    });
    return order;
  }

  private update(request: Observable<CartResponse>) {
    return this.run(async () => this.state.set((await firstValueFrom(request)).items));
  }

  /** One request at a time, with a shared error message. Resolves to true on success. */
  private async run(action: () => Promise<void>): Promise<boolean> {
    if (this.busy()) return false;
    this.busy.set(true);
    this.error.set(null);
    try {
      await action();
      return true;
    } catch (err) {
      this.error.set(
        (err instanceof HttpErrorResponse && err.error?.error?.message) ||
          'Something went wrong. Please try again.',
      );
      return false;
    } finally {
      this.busy.set(false);
    }
  }
}
