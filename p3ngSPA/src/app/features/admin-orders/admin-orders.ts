import { Component } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';

import type { OrderSummary } from '../../core/services/order-history-service';
import { inject, OnInit, signal } from '@angular/core';
import { AdminOrdersService } from '../../core/services/admin-orders-service';

@Component({
  selector: 'app-admin-orders',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './admin-orders.html',
})
export class AdminOrders implements OnInit {
  private readonly adminOrdersService = inject(AdminOrdersService);

  readonly orders = signal<OrderSummary[]>([]);
  readonly loading = signal(true);
  readonly error = signal(false);

  ngOnInit(): void {
    this.adminOrdersService.getOrders().subscribe({
      next: (response) => {
        this.orders.set(response.orders);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(true);
        this.loading.set(false);
      },
    });
  }
}