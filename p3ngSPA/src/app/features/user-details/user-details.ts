import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators, AsyncValidatorFn } from '@angular/forms';
import { firstValueFrom, timer, switchMap, map, catchError, of } from 'rxjs';
import { AuthService } from '../../core/services/auth-service';
import { ListingCard } from '../../shared/listing-card/listing-card';
import { OrderSummary, OrderSummaryCard } from './components/order-summary-card/order-summary-card';
import { UpdateUserData } from '../../core/services/auth-service';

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
    displayname: ['', [Validators.required, Validators.pattern(/.*\S.*/), Validators.maxLength(50)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    currentPassword: ['', Validators.required],
    newPassword: ['', [Validators.minLength(8), Validators.maxLength(72), this.auth.passwordExcludesWhitespace]],
    repeatPassword: [''],
    }, { validators: this.auth.newPasswordsMatch }
  );

  private readonly messages: Record<string, Record<string, string>> = {
    displayname: {
      required: 'Display name is required.',
      pattern: 'Display name cannot be blank.',
      maxlength: 'Display name cannot exceed 50 characters.',
    },
    email: {
      required: 'Email is required.',
      email: 'Enter a valid email address.',
      maxlength: 'Email is too long.',
      emailTaken: 'That email is already in use.',
    },
    currentPassword: {
      required: 'Current password is required.',
    },
    newPassword: {
      minlength: 'Password must be at least 8 characters.',
      maxlength: 'Password cannot exceed 72 characters.',
      noWhitespace: 'Password cannot include whitespace characters.',
    },
    repeatPassword: {
      required: 'Please confirm your new password.',
    },
  };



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
    this.form.setValue({ displayname: user.displayname, email: user.email, currentPassword: '' , newPassword: '', repeatPassword: '' });
    this.profileError.set(null);
    this.editing.set(true);
  }

  async saveProfile() {
    if (this.saving()) return;

    this.form.markAllAsTouched();

    if (this.form.invalid) return;

    const user = this.auth.currentUser();
    if (!user) return;

    const {
      displayname,
      email,
      currentPassword,
      newPassword,
    } = this.form.getRawValue();

    const data: UpdateUserData = {
      currentPassword,
    };

    if (displayname.trim() !== user.displayname) {
      data.displayname = displayname.trim();
    }

    const normalizedEmail = email.trim().toLowerCase();

    if (normalizedEmail !== user.email.toLowerCase()) {
      data.email = normalizedEmail;
    }

    if (newPassword) {
      data.newPassword = newPassword;
    }

    if (Object.keys(data).length === 1) {
      this.profileError.set('No profile changes were made.');
      return;
    }

    this.saving.set(true);
    this.profileError.set(null);

    try {
      const result = await this.auth.updateUser(data);

      if (!result.ok) {
        this.profileError.set(result.error ?? 'Update failed.');
        return;
      }

      this.form.controls.currentPassword.reset();
      this.form.controls.newPassword.reset();
      this.form.controls.repeatPassword.reset();

      this.editing.set(false);
    } finally {
      this.saving.set(false);
    }
  }

  protected errorFor(name: string): string | null {
    const control = this.form.get(name);
    if (!control?.touched) return null;

    if (control.errors) {
      const key = Object.keys(control.errors)[0];
      return this.messages[name]?.[key] ?? 'This value is not valid.';
    }

    if (
      name === 'repeatPassword' &&
      this.form.hasError('passwordMismatch')
    ) {
      return 'Passwords do not match.';
    }

    return null;
  }
}
