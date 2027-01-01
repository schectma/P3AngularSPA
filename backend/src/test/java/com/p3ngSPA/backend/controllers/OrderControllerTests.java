package com.p3ngSPA.backend.controllers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.security.SecurityConfig;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.OrderService;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean OrderService orderService;
    @MockitoBean UserDetailsService userDetailsService;

    private RequestPostProcessor loggedIn() {
        User account = new User();
        account.setId(1L);
        account.setEmail("ann@example.com");
        account.setPasswordHash("unused");
        return user(new UserDetailsAdapter(account));
    }

    @Test
    void anonymousUsersAreRejected() throws Exception {
        mvc.perform(get("/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void checkoutReturnsTheCreatedOrder() throws Exception {
        when(orderService.checkout(1L)).thenReturn(new OrderSummary(5L, 1L, List.of(2L),
                OrderSummary.OrderStatus.PAID, new BigDecimal("25.00"), Instant.now(), List.of()));

        mvc.perform(post("/orders/checkout").with(loggedIn()).with(csrf()))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.orderId").value(5))
           .andExpect(jsonPath("$.status").value("paid"))
           .andExpect(jsonPath("$.sellerIds[0]").value(2));
    }

    @Test
    void ordersDefaultToTheBuyerRole() throws Exception {
        mvc.perform(get("/orders").with(loggedIn()))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.orders").isArray());

        verify(orderService).findOrders(1L, "buyer");
    }

    @Test
    void ordersPassTheRequestedRole() throws Exception {
        mvc.perform(get("/orders").param("role", "all").with(loggedIn()))
           .andExpect(status().isOk());

        verify(orderService).findOrders(1L, "all");
    }
}
