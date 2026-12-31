package com.p3ngSPA.backend.services;

import java.util.List;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;

public interface CartService {
    public Cart getCartByID(Long id);
    public List<CartItem> getAllItemsInCart(Cart cart);
    public CartItem addItemToCart(CartItem item);
    public CartItem updateCartItemQuantity(Long itemID, Integer quantity);
    public CartItem removeCartItem(Long itemID);
}
