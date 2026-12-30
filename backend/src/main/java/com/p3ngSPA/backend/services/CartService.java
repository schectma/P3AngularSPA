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
    //public CartItem updateCartItemQuantity(CartItem item, int quantity);
    //public CartItem deleteCartItem(CartItem item, Long cartID);
}
