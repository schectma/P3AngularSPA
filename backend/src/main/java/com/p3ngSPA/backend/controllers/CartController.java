package com.p3ngSPA.backend.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.services.CartService;

@RequestMapping("/cart")
@RestController
public class CartController {
    
    @Autowired
    private CartService service;

    @GetMapping()
    public ResponseEntity<List<CartItem>> getAllItemsInCart(){
        //return new ResponseEntity<>(this.service.getAllItemsInCart(cart), HttpStatus.OK);
        return new ResponseEntity<>(List.of(), HttpStatus.OK);
    }

    @PostMapping("/items")
    public ResponseEntity<Cart> addItemToCart(@RequestBody CartItem item){
        this.service.addItemToCart(item);
        Cart linkedCart = this.service.getCartByID(item.getCart().getId());
        return new ResponseEntity<>(linkedCart, HttpStatus.CREATED);
    }
}