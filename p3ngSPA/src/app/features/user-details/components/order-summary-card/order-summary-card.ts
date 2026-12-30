import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';

export interface OrderItemSummary {
  listingId: number;
  title: string;
  productName: string;
  imageUrl?: string | null;
  saleType: string;
}

export interface OrderSummary {
  orderId: number;
  buyerId: number;
  status: 'pending_payment' | 'paid';
  total: number;
  createdAt: string;
  items?: OrderItemSummary[];
}

@Component({
  selector: 'app-order-summary-card',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './order-summary-card.html',
})
export class OrderSummaryCard {
  readonly order = input.required<OrderSummary>();
  readonly viewerId = input.required<number>();

  protected readonly type = computed(() => {
    const direction = this.order().buyerId === this.viewerId() ? 'Purchase' : 'Sale';
    const items = this.order().items ?? [];
    if (items.length === 0) return direction;
    const auction = items.some(i => i.saleType === 'AUCTION');
    return `${direction} · ${auction ? 'Auction' : 'Buy now'}`;
  });
}
