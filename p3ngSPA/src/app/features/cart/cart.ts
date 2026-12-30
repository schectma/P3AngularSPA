import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CartService } from '../../core/services/cart-service';
import { CartItemCard } from '../../shared/cart-item-card/cart-item-card';

@Component({
  selector: 'app-cart',
  imports: [CurrencyPipe, RouterLink, CartItemCard],
  templateUrl: './cart.html',
})
export class Cart {
  protected readonly cart = inject(CartService);
}
