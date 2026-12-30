package com.p3ngSPA.backend.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.services.CartService;

@RequestMapping("/cart")
@RestController
public class CartController {
    
    @Autowired
    private CartService service;

    @GetMapping()
    public ResponseEntity<List<CartItem>> getAllItemsInCart(@RequestBody Cart cart){
        return new ResponseEntity<>(this.service.getAllItemsInCart(cart), HttpStatus.OK);
    }
}