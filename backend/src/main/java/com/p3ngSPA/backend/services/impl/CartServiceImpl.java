package com.p3ngSPA.backend.services.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.repository.CartItemRepository;
import com.p3ngSPA.backend.services.CartService;

@Service
public class CartServiceImpl implements CartService {
    
    @Autowired
    private CartItemRepository itemRepository;

    public List<CartItem> getAllItemsInCart(Cart cart){
        return itemRepository.findAllByCart_Id(cart.getId());
    }
}
