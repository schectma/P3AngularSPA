import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CartItemCard } from './cart-item-card';
import { CartService, CartItem } from '../../core/services/cart-service';

describe('CartItemCard', () => {
  let component: CartItemCard;
  let fixture: ComponentFixture<CartItemCard>;

  const item: CartItem = {
    itemId: 1,
    title: 'Test Product',
    listingId: 1,
    imageUrl: '/images/test.jpg',
    price: 25,
    stock: 10,
    quantity: 2,
  };

  const cart = {
    busy: vi.fn(() => false),
    remove: vi.fn(),
    setQuantity: vi.fn(),
  };

  beforeEach(async () => {
    cart.busy.mockReturnValue(false);
    cart.remove.mockReset();
    cart.setQuantity.mockReset();

    await TestBed.configureTestingModule({
      imports: [CartItemCard],
      providers: [
        { provide: CartService, useValue: cart },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CartItemCard);
    fixture.componentRef.setInput('item', item);

    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display item details and handle cart actions', () => {
    const element: HTMLElement = fixture.nativeElement;

    expect(element.textContent).toContain('Test Product');
    expect(element.textContent).toContain('2');
    expect(element.textContent).toContain('10 in stock');

    element.querySelector<HTMLButtonElement>('[aria-label="Increase quantity"]')!.click();
    expect(cart.setQuantity).toHaveBeenCalledWith(item, 3);

    element.querySelector<HTMLButtonElement>('[aria-label="Decrease quantity"]')!.click();
    expect(cart.setQuantity).toHaveBeenCalledWith(item, 1);

    element.querySelector<HTMLButtonElement>('[aria-label="Remove Test Product"]')!.click();
    expect(cart.remove).toHaveBeenCalledWith(1);
  });
});