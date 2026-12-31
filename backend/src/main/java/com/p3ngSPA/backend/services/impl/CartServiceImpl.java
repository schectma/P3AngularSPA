package com.p3ngSPA.backend.services.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.repository.CartItemRepository;
import com.p3ngSPA.backend.repository.CartRepository;
import com.p3ngSPA.backend.services.CartService;

@Service
public class CartServiceImpl implements CartService {
    
    @Autowired
    private CartRepository repository;

    @Autowired
    private CartItemRepository itemRepository;

    public Cart getCartByID(Long id){
        return this.repository.findById(id).orElseThrow(() -> new RuntimeException("No cart with ID #" + id + " exists!"));
    }

    public List<CartItem> getAllItemsInCart(Cart cart){
        return itemRepository.findAllByCart_Id(cart.getId());
    }

    public CartItem addItemToCart(CartItem item){
        return this.itemRepository.save(item);
    }

    public CartItem updateCartItemQuantity(Long itemID, Integer quantity){
        CartItem item = this.itemRepository.findById(itemID).orElseThrow(() -> new RuntimeException("No cart item with ID " + itemID + " exists!"));
        item.setQuantity(quantity);
        return this.itemRepository.save(item);
    }

    public CartItem removeCartItem(Long itemID){
        CartItem item = this.itemRepository.findById(itemID).orElseThrow(() -> new RuntimeException("No cart item with ID " + itemID + " exists!"));
        this.itemRepository.delete(item);
        return item;
    }
}
