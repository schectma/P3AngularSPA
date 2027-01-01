import { computed, inject, Injectable, Service, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { AuthService } from './auth-service';

export type OrderRole = 'buyer' | 'seller' | 'all';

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

interface OrdersResponse {
  orders: OrderSummary[];
}

const ORDERS_PER_PAGE = 3;

@Service()
export class OrderHistoryService {
  private readonly auth = inject(AuthService);

  readonly role = signal<OrderRole>('buyer');
  readonly page = signal(0);

  readonly orders = httpResource<OrdersResponse>(() => {
    if (!this.auth.currentUser()) {
      return undefined;
    }

    return `/api/orders?role=${this.role()}`;
  });

  private readonly allOrders = computed(
    () => this.orders.value()?.orders ?? [],
  );

  readonly orderPages = computed(() =>
    Math.ceil(this.allOrders().length / ORDERS_PER_PAGE),
  );

  readonly visibleOrders = computed(() => {
    const start = this.page() * ORDERS_PER_PAGE;

    return this.allOrders().slice(
      start,
      start + ORDERS_PER_PAGE,
    );
  });

  setRole(role: OrderRole): void {
    this.role.set(role);
    this.page.set(0);
  }

  previousPage(): void {
    this.page.update(page => Math.max(0, page - 1));
  }

  nextPage(): void {
    this.page.update(page =>
      Math.min(page + 1, Math.max(0, this.orderPages() - 1)),
    );
  }
}