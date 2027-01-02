package com.p3ngSPA.backend.controllers;

import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.services.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Map<String, List<OrderSummary>> getOrders() {
        return Map.of("orders", orderService.findAllOrders());
    }
}