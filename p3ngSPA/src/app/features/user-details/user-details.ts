import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/services/auth-service';
import { ListingCard } from '../../shared/listing-card/listing-card';
import { OrderSummary, OrderSummaryCard } from './components/order-summary-card/order-summary-card';

type Filter = 'all' | 'active' | 'inactive';
type OrderRole = 'buyer' | 'seller';

interface ListingPage {
  content: any[];
  totalPages?: number;
  page?: { totalPages: number };
}

const LISTINGS_PER_PAGE = 4;
const ORDERS_PER_PAGE = 3;

@Component({
  selector: 'app-user-details',
  imports: [ReactiveFormsModule, ListingCard, OrderSummaryCard],
  templateUrl: './user-details.html',
})
export class UserDetails {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);
  protected readonly auth = inject(AuthService);
  protected readonly orderRole = signal<OrderRole>('buyer');
  protected readonly orderPage = signal(0);


  // ---------- profile ----------
  protected readonly editing = signal(false);
  protected readonly saving = signal(false);
  protected readonly profileError = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group({
    displayname: ['', [Validators.required, Validators.maxLength(50)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.minLength(8), Validators.maxLength(72)]],
  });

  protected readonly filter = signal<Filter>('all');
  protected readonly listingPage = signal(0);
  protected readonly listings = httpResource<ListingPage>(() => {
    const user = this.auth.currentUser();
    if (!user) return undefined;
    const filter = this.filter();
    return {
      url: '/api/listings',
      params: {
        sellerId: user.id,
        page: this.listingPage(),
        size: LISTINGS_PER_PAGE,
        sort: 'id,desc',
        ...(filter === 'all' ? {} : filter === 'active' ? { isActive: true } : { isActive: false }),
      },
    };
  });

  protected readonly listingPages = computed(() => {
    const res = this.listings.hasValue() ? this.listings.value() : undefined;
    return res?.totalPages ?? res?.page?.totalPages ?? 0;
  });


  protected readonly orders = httpResource<{ orders: OrderSummary[] }>(() => {
    if (!this.auth.currentUser()) return undefined;

    return {
      url: '/api/orders',
      params: {
        role: this.orderRole(),
      },
    };
  });

  private readonly allOrders = computed(
    () => this.orders.value()?.orders ?? [],
  );

  protected readonly orderPages = computed(
    () => Math.ceil(this.allOrders().length / ORDERS_PER_PAGE),
  );

  protected readonly visibleOrders = computed(() => {
    const start = this.orderPage() * ORDERS_PER_PAGE;

    return this.allOrders().slice(
      start,
      start + ORDERS_PER_PAGE,
    );
  });

  protected setOrderRole(value: OrderRole): void {
    this.orderRole.set(value);
    this.orderPage.set(0);
  }

  setFilter(value: string) {
    this.filter.set(value as Filter);
    this.listingPage.set(0);
  }

  startEdit() {
    const user = this.auth.currentUser();
    if (!user) return;
    this.form.setValue({ displayname: user.displayname, email: user.email, password: '' });
    this.profileError.set(null);
    this.editing.set(true);
  }

  async saveProfile() {
    if (this.form.invalid || this.saving()) return;
    const { displayname, email, password } = this.form.getRawValue();
    this.saving.set(true);
    this.profileError.set(null);
    try {
      await firstValueFrom(
        this.http.patch('/api/user', {
          displayname: displayname.trim(),
          email: email.trim(),
          ...(password ? { password } : {}),
        }),
      );
      await this.auth.restoreSession(); // reload the updated user
      this.editing.set(false);
    } catch (err) {
      this.profileError.set(
        (err instanceof HttpErrorResponse && err.error?.error?.message) || 'Update failed.',
      );
    } finally {
      this.saving.set(false);
    }
  }
}
