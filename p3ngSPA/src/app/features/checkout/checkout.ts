import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CartService, PlacedOrder } from '../../core/services/cart-service';

@Component({
  selector: 'app-checkout',
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink],
  templateUrl: './checkout.html',
})
export class Checkout implements OnInit {
  protected readonly cart = inject(CartService);
  private readonly fb = inject(FormBuilder);
  protected readonly placed = signal<PlacedOrder | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    cardNum: ['', [Validators.required, Validators.pattern(/^[0-9 ]{13,23}$/)]],
    expDate: ['', [Validators.required, Validators.pattern(/^(0[1-9]|1[0-2])\/[0-9]{2}$/)]],
    securityNum: ['', [Validators.required, Validators.pattern(/^[0-9]{3,4}$/)]],
    name: ['', Validators.required],
    line1: ['', Validators.required],
    city: ['', Validators.required],
    state: [''],
    postalCode: ['', Validators.required],
    country: ['', Validators.required],
  });

  protected readonly sections = [
    {
      title: 'Payment Information',
      fields: [
        { key: 'cardNum', label: 'Card number', auto: 'off', error: 'Enter 13 to 19 digits.', wide: true },
        { key: 'expDate', label: 'Expiry (MM/YY)', auto: 'off', error: 'Use MM/YY.', wide: false },
        { key: 'securityNum', label: 'Security code', auto: 'off', error: 'Enter 3 or 4 digits.', wide: false },
      ],
    },
    {
      title: 'Shipping Address',
      fields: [
        { key: 'name', label: 'Full name', auto: 'name', error: 'Name is required.', wide: true },
        { key: 'line1', label: 'Street address', auto: 'street-address', error: 'Address is required.', wide: true },
        { key: 'city', label: 'City', auto: 'address-level2', error: 'City is required.', wide: false },
        { key: 'state', label: 'State (optional)', auto: 'address-level1', error: '', wide: false },
        { key: 'postalCode', label: 'Postal code', auto: 'postal-code', error: 'Postal code is required.', wide: false },
        { key: 'country', label: 'Country', auto: 'country-name', error: 'Country is required.', wide: false },
      ],
    },
  ];

  ngOnInit() {
    void this.cart.load();
  }

  protected showError(key: string): boolean {
    const control = this.form.get(key);
    return !!control && control.touched && control.invalid;
  }

  async placeOrder() {
    if (this.form.invalid || this.cart.busy()) return;
    // The form is never sent: there is no payment processing.
    const order = await this.cart.checkout();
    if (order) {
      this.form.reset();
      this.placed.set(order);
    }
  }
}
