package com.p3ngSPA.backend.controllers;

import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.security.SecurityConfig;
import com.p3ngSPA.backend.services.OrderService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminOrderController.class)
@Import(SecurityConfig.class)
class AdminOrderControllerTests {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    OrderService orderService;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void adminCanRetrieveEmptyOrders() throws Exception {
        when(orderService.findAllOrders()).thenReturn(List.of());

        mvc.perform(get("/admin/orders")
                .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders").isArray())
                .andExpect(jsonPath("$.orders").isEmpty());

        verify(orderService).findAllOrders();
    }

    @Test
    void regularUserCannotRetrieveOrders() throws Exception {
        mvc.perform(get("/admin/orders")
                .with(user("user@example.com").roles("USER")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    @Test
    void anonymousUserCannotRetrieveOrders() throws Exception {
        mvc.perform(get("/admin/orders"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    void adminCanRetrieveOrders() throws Exception {
        OrderSummary summary = new OrderSummary(
                5L,
                1L,
                List.of(2L),
                OrderSummary.OrderStatus.PAID,
                new java.math.BigDecimal("30.00"),
                java.time.Instant.parse("2027-01-02T12:00:00Z"),
                List.of()
        );

        when(orderService.findAllOrders()).thenReturn(List.of(summary));

        mvc.perform(get("/admin/orders")
                .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders.length()").value(1))
                .andExpect(jsonPath("$.orders[0].orderId").value(5))
                .andExpect(jsonPath("$.orders[0].buyerId").value(1))
                .andExpect(jsonPath("$.orders[0].sellerIds[0]").value(2))
                .andExpect(jsonPath("$.orders[0].status").value("paid"))
                .andExpect(jsonPath("$.orders[0].total").value(30.00));
    }
}