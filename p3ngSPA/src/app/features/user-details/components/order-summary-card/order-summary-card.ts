import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, input, signal, inject, effect} from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/services/auth-service';
import { User } from '../../../../core/services/auth-service';

export interface OrderItemSummary {
  listingId: number;
  sellerId: number;
  title: string;
  quantity: number;
  price: number;
}

export interface OrderSummary {
  orderId: number;
  buyerId: number;
  sellerIds: number[];
  status: 'pending_payment' | 'paid';
  total: number;
  createdAt: string;
  items: OrderItemSummary[];
}

@Component({
  selector: 'app-order-summary-card',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './order-summary-card.html',
})
export class OrderSummaryCard {
  readonly order = input.required<OrderSummary>();
  readonly viewerId = input.required<number>();
  private readonly auth = inject(AuthService);

  protected readonly buyer = signal<User | undefined>(undefined);
  protected readonly buyerLoading = signal(false);

  protected readonly isSeller = computed(
    () => this.order().buyerId !== this.viewerId()
  );
  
  protected readonly isMultipleItems = computed(
    () => this.order().items.length > 1,
  );


  protected readonly type = computed(() => {
    const direction = this.order().buyerId === this.viewerId() ? 'Purchase' : 'Sale';
    return direction;
  });

  protected lineTotal(quantity: number, price: number): number {
    return quantity * price;
  }

  constructor() {
    effect((onCleanup) => {
      const buyerId = this.isSeller() ? this.order().buyerId : undefined;

      this.buyer.set(undefined);

      if (buyerId === undefined) {
        this.buyerLoading.set(false);
        return;
      }

      let active = true;
      this.buyerLoading.set(true);

      onCleanup(() => {
        active = false;
      });

      void this.auth.getUserById(buyerId).then(user => {
        if (active) {
          this.buyer.set(user);
          this.buyerLoading.set(false);
        }
      });
    });
  }
}
