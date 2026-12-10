package com.vasyan.documentation.docs.article;

import com.vasyan.documentation.docs.config.SecurityConfig;
import com.vasyan.documentation.docs.security.CustomUserDetailsService;
import com.vasyan.documentation.docs.security.UserPrincipal;
import com.vasyan.documentation.docs.user.Role;
import com.vasyan.documentation.docs.user.User;
import com.vasyan.documentation.docs.user.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ArticleController.class)
@Import(SecurityConfig.class)
class ArticleControllerSecurityTest {

    @Autowired MockMvc mvc;

    @MockitoBean ArticleService articleService;
    @MockitoBean UserService userService;
    @MockitoBean CustomUserDetailsService userDetailsService;

    private UserPrincipal principal(String name, Role role) {
        User u = new User();
        u.setUsername(name);
        u.setRole(role);
        return new UserPrincipal(u);
    }

    @Test
    @DisplayName("Гость открывает список статей (200)")
    void guestCanViewList() throws Exception {
        when(articleService.listPublic(any())).thenReturn(Page.empty());
        mvc.perform(get("/articles"))
                .andExpect(status().isOk())
                .andExpect(view().name("articles/list"));
    }

    @Test
    @DisplayName("Гость на /articles/new → редирект на логин")
    void guestRedirectedToLogin() throws Exception {
        mvc.perform(get("/articles/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("OBSERVER на /articles/new → /access-denied")
    void observerRedirectedToAccessDenied() throws Exception {
        mvc.perform(get("/articles/new")
                        .with(user(principal("bob", Role.OBSERVER))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/access-denied"));
    }

    @Test
    @DisplayName("AUTHOR видит форму создания (200)")
    void authorCanOpenNewForm() throws Exception {
        mvc.perform(get("/articles/new")
                        .with(user(principal("bob", Role.AUTHOR))))
                .andExpect(status().isOk())
                .andExpect(view().name("articles/form"));
    }

    @Test
    @DisplayName("ADMIN видит форму создания (200)")
    void adminCanOpenNewForm() throws Exception {
        mvc.perform(get("/articles/new")
                        .with(user(principal("root", Role.ADMIN))))
                .andExpect(status().isOk())
                .andExpect(view().name("articles/form"));
    }
}