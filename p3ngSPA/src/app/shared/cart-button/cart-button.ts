import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CartService } from '../../core/services/cart-service';

@Component({
    selector: 'app-cart-button',
    imports: [RouterLink],
    templateUrl: './cart-button.html'
})
export class CartButton {
    private cart = inject(CartService);

    cartItemCount = computed(() =>
        this.cart.items().reduce(
            (total, item) => total + item.quantity,
            0
        )
    );
    private isLoggedIn = computed(() => this.cart.isLoggedIn());
}