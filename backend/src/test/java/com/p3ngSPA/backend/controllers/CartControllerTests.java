package com.p3ngSPA.backend.controllers;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.p3ngSPA.backend.dto.CartResponse;
import com.p3ngSPA.backend.exception.GlobalExceptionHandler;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.CartService;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {
    @Mock CartService cartService;
    @InjectMocks CartController controller;

    private MockMvc mvc;
    private final CartResponse emptyCart = new CartResponse(1L, List.of());

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        User user = new User();
        user.setId(4L);
        user.setEmail("ann@example.com");
        UserDetailsAdapter principal = new UserDetailsAdapter(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCartReturnsTheUsersCart() throws Exception {
        when(cartService.getCart(4L)).thenReturn(emptyCart);

        mvc.perform(get("/cart"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.cartId").value(1));
    }

    @Test
    void addItemReturnsCreated() throws Exception {
        when(cartService.addItem(4L, 7L, 2)).thenReturn(emptyCart);

        mvc.perform(post("/cart/items").contentType("application/json")
                        .content("{\"listingId\":7,\"quantity\":2}"))
           .andExpect(status().isCreated());
    }

    @Test
    void addItemRejectsZeroQuantity() throws Exception {
        mvc.perform(post("/cart/items").contentType("application/json")
                        .content("{\"listingId\":7,\"quantity\":0}"))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void updateItemPassesTheNewQuantity() throws Exception {
        when(cartService.updateQuantity(4L, 9L, 3)).thenReturn(emptyCart);

        mvc.perform(patch("/cart/items/9").contentType("application/json")
                        .content("{\"quantity\":3}"))
           .andExpect(status().isOk());
    }

    @Test
    void removeItemReturnsNoContent() throws Exception {
        mvc.perform(delete("/cart/items/9")).andExpect(status().isNoContent());

        verify(cartService).removeItem(4L, 9L);
    }
}
