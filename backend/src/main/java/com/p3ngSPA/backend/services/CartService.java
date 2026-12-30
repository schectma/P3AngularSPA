package com.p3ngSPA.backend.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.repository.CartRepository;

public interface CartService {
    public Cart getCartByID(Long id);
    public List<CartItem> getAllItemsInCart(Cart cart);
    public CartItem addItemToCart(CartItem item);
    public CartItem updateCartItemQuantity(Long itemID, int quantity);
    public CartItem removeCartItem(Long itemID);
}
