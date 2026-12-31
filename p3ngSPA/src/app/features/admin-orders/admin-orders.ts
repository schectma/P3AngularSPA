import { Component } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';

interface OrderSummary {
  orderId: number;
  buyerId: number;
  status: string;
  total: number;
  createdAt: string;
}

@Component({
  selector: 'app-admin-orders',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './admin-orders.html',
})
export class AdminOrders {
  orders: OrderSummary[] = [];
}