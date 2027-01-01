package com.p3ngSPA.backend.security;

import com.p3ngSPA.backend.controllers.AuthController;
import com.p3ngSPA.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.annotation.DirtiesContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class SecurityConfigTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserRepository users;

    private final RequestPostProcessor normalUser = user("u@example.com").roles("USER");
    private final RequestPostProcessor admin = user("a@example.com").roles("ADMIN");

    private void assertAllowed(int status) {
        assertNotEquals(401, status);
        assertNotEquals(403, status);
    }

    @Test
    void anonymousGetsJson401() throws Exception {
        mvc.perform(get("/cart"))
           .andExpect(status().isUnauthorized())
           .andExpect(jsonPath("$.error.code").value("unauthorized"));
    }

    @Test
    void catalogAndSearchArePublic() throws Exception {
        for (String path : new String[] {"/listings", "/products", "/categories", "/search"}) {
            assertAllowed(mvc.perform(get(path)).andReturn().getResponse().getStatus());
        }
    }

    @Test
    void swaggerIsPublic() throws Exception {
        for (String path : new String[] {"/swagger-ui/index.html", "/v3/api-docs"}) {
            assertAllowed(mvc.perform(get(path)).andReturn().getResponse().getStatus());
        }
    }

    @Test
    void normalUserCannotUseAdminRoutes() throws Exception {
        mvc.perform(post("/products").with(normalUser).with(csrf()))
           .andExpect(status().isForbidden());
        mvc.perform(get("/reports").with(normalUser))
           .andExpect(status().isForbidden());
    }

    @Test
    void adminCanUseAdminRoutes() throws Exception {
        assertAllowed(mvc.perform(post("/products").with(admin).with(csrf()))
                .andReturn().getResponse().getStatus());
    }

    @Test
    void writeWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/cart/items").with(normalUser))
           .andExpect(status().isForbidden())
           .andExpect(jsonPath("$.error.code").value("forbidden"));
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void getRequestIssuesCsrfCookieForWholeSite() throws Exception {
        mvc.perform(get("/listings"))
            .andExpect(cookie().exists("XSRF-TOKEN"))
            .andExpect(cookie().path("XSRF-TOKEN", "/"))
            .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    void logoutEndsSession() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mvc.perform(post("/logout").session(session).with(normalUser).with(csrf()))
           .andExpect(status().isNoContent());

        assertTrue(session.isInvalid());
    }

    @Test
    void anonymousCannotViewAdminOrders() throws Exception {
        mvc.perform(get("/admin/orders"))
        .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserCannotViewAdminOrders() throws Exception {
        mvc.perform(get("/admin/orders").with(normalUser))
        .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminOrders() throws Exception {
        assertAllowed(mvc.perform(get("/admin/orders").with(admin))
                .andReturn().getResponse().getStatus());
    }
}