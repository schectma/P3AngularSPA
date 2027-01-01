import { CurrencyPipe } from '@angular/common';
import { Component, inject, input } from '@angular/core';
import { CartItem, CartService } from '../../core/services/cart-service';

@Component({
  selector: 'app-cart-item-card',
  imports: [CurrencyPipe],
  templateUrl: './cart-item-card.html',
})
export class CartItemCard {
  readonly item = input.required<CartItem>();
  protected readonly cart = inject(CartService);
}
