import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CartItemCard } from './cart-item-card';
import { CartService } from '../../core/services/cart-service';

describe('CartItemCard', () => {
  let component: CartItemCard;
  let fixture: ComponentFixture<CartItemCard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CartItemCard],
      providers: [
        {
          provide: CartService,
          useValue: {
            items: () => [],
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CartItemCard);

    fixture.componentRef.setInput('item', {
      // Add the required CartItem properties here.
    });

    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});