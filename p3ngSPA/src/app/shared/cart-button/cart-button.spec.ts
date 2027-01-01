import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { CartButton } from './cart-button';
import { CartService, CartItem } from '../../core/services/cart-service';
import { AuthService } from '../../core/services/auth-service';

describe('CartButton', () => {
  let component: CartButton;
  let fixture: ComponentFixture<CartButton>;

  const items = signal<CartItem[]>([
    { itemId: 1, title: 'Product 1', imageUrl: '', listingId: 1, price: 10, stock: 5, quantity: 2 },
    { itemId: 2, title: 'Product 2', imageUrl: '', listingId: 2, price: 20, stock: 5, quantity: 3 },
  ]);

  beforeEach(async () => {
    items.set([
      { itemId: 1, title: 'Product 1', imageUrl: '', listingId: 1, price: 10, stock: 5, quantity: 2 },
      { itemId: 2, title: 'Product 2', imageUrl: '', listingId: 2, price: 20, stock: 5, quantity: 3 },
    ]);

    await TestBed.configureTestingModule({
      imports: [CartButton],
      providers: [
        provideRouter([]),
        {
          provide: CartService,
          useValue: { 
            items: items.asReadonly(),
            isLoggedIn: () => true,
           },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CartButton);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display the total quantity of cart items', () => {
    expect(component.cartItemCount()).toBe(5);

    items.set([
      { itemId: 1, title: 'Product 1', imageUrl: '', listingId: 1, price: 10, stock: 5, quantity: 4 },
    ]);

    fixture.detectChanges();

    expect(component.cartItemCount()).toBe(4);
  });
});