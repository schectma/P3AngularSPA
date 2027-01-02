import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import type { OrderSummary } from './order-history-service';

export interface AdminOrdersResponse {
  orders: OrderSummary[];
}

@Injectable({
  providedIn: 'root',
})
export class AdminOrdersService {
  private readonly http = inject(HttpClient);

  getOrders(): Observable<AdminOrdersResponse> {
    return this.http.get<AdminOrdersResponse>('/api/admin/orders');
  }
}