package com.vasyan.documentation.docs.article;

import com.vasyan.documentation.docs.article.dto.ArticleForm;
import com.vasyan.documentation.docs.common.exception.ArticleNotFoundException;
import com.vasyan.documentation.docs.common.util.HtmlSanitizerUtil;
import com.vasyan.documentation.docs.user.Role;
import com.vasyan.documentation.docs.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArticleServiceTest {

    private ArticleRepository repository;
    private HtmlSanitizerUtil sanitizer;
    private ArticleService service;

    @BeforeEach
    void setUp() {
        repository = mock(ArticleRepository.class);
        sanitizer = mock(HtmlSanitizerUtil.class);
        when(sanitizer.sanitize(anyString())).thenAnswer(i -> i.getArgument(0));
        service = new ArticleService(repository, sanitizer);
    }

    private User user(String name, Role role) {
        User u = new User();
        u.setUsername(name);
        u.setRole(role);
        return u;
    }

    private Article article(Long id, User author) {
        Article a = new Article();
        a.setId(id);
        a.setAuthor(author);
        a.setTitle("t");
        a.setContent("c");
        a.setVisible(true);
        return a;
    }

    private ArticleForm form() {
        ArticleForm f = new ArticleForm();
        f.setTitle("new");
        f.setContent("<p>new content</p>");
        return f;
    }

    // ---- canCreate ----

    @Test
    @DisplayName("OBSERVER не может создавать")
    void observerCannotCreate() {
        assertThat(service.canCreate(user("bob", Role.OBSERVER))).isFalse();
    }

    @Test
    @DisplayName("AUTHOR может создавать")
    void authorCanCreate() {
        assertThat(service.canCreate(user("bob", Role.AUTHOR))).isTrue();
    }

    @Test
    @DisplayName("ADMIN может создавать")
    void adminCanCreate() {
        assertThat(service.canCreate(user("root", Role.ADMIN))).isTrue();
    }

    @Test
    @DisplayName("null-пользователь не может создавать")
    void nullCannotCreate() {
        assertThat(service.canCreate(null)).isFalse();
    }

    // ---- canEdit ----

    @Test
    @DisplayName("AUTHOR редактирует свою статью")
    void authorCanEditOwn() {
        User alice = user("alice", Role.AUTHOR);
        Article a = article(1L, alice);
        assertThat(service.canEdit(a, alice)).isTrue();
    }

    @Test
    @DisplayName("AUTHOR не редактирует чужую статью")
    void authorCannotEditOthers() {
        User alice = user("alice", Role.AUTHOR);
        User bob = user("bob", Role.AUTHOR);
        Article a = article(1L, alice);
        assertThat(service.canEdit(a, bob)).isFalse();
    }

    @Test
    @DisplayName("ADMIN редактирует любую статью")
    void adminCanEditAny() {
        User alice = user("alice", Role.AUTHOR);
        User root = user("root", Role.ADMIN);
        Article a = article(1L, alice);
        assertThat(service.canEdit(a, root)).isTrue();
    }

    @Test
    @DisplayName("OBSERVER не редактирует даже свою статью")
    void observerCannotEdit() {
        User obs = user("obs", Role.OBSERVER);
        Article a = article(1L, obs);
        assertThat(service.canEdit(a, obs)).isFalse();
    }

    // ---- create ----

    @Test
    @DisplayName("create отказывает OBSERVER")
    void createRejectsObserver() {
        assertThatThrownBy(() -> service.create(form(), user("bob", Role.OBSERVER)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("create сохраняет статью и санитизирует контент")
    void createSavesSanitizedArticle() {
        User alice = user("alice", Role.AUTHOR);
        when(sanitizer.sanitize("<p>new content</p>")).thenReturn("<p>clean</p>");
        when(repository.save(any(Article.class))).thenAnswer(i -> i.getArgument(0));

        Article created = service.create(form(), alice);

        assertThat(created.getAuthor()).isSameAs(alice);
        assertThat(created.getContent()).isEqualTo("<p>clean</p>");
        assertThat(created.getTitle()).isEqualTo("new");
    }

    @Test
    @DisplayName("create отказывает, если после санитайзера пусто")
    void createRejectsEmptyAfterSanitize() {
        when(sanitizer.sanitize(anyString())).thenReturn("");

        assertThatThrownBy(() -> service.create(form(), user("alice", Role.AUTHOR)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- update ----

    @Test
    @DisplayName("update отказывает не-владельцу")
    void updateRejectsNonOwner() {
        User alice = user("alice", Role.AUTHOR);
        User bob = user("bob", Role.AUTHOR);
        Article a = article(1L, alice);
        when(repository.findById(1L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.update(1L, form(), bob))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("update обновляет статью у владельца")
    void updateByOwnerSucceeds() {
        User alice = user("alice", Role.AUTHOR);
        Article a = article(1L, alice);
        when(repository.findById(1L)).thenReturn(Optional.of(a));

        service.update(1L, form(), alice);

        assertThat(a.getTitle()).isEqualTo("new");
    }

    @Test
    @DisplayName("update на несуществующей статье → ArticleNotFoundException")
    void updateMissingThrowsNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, form(), user("alice", Role.AUTHOR)))
                .isInstanceOf(ArticleNotFoundException.class);
    }

    // ---- getForView ----

    @Test
    @DisplayName("Гость не видит черновик")
    void guestCannotSeeDraft() {
        Article draft = article(1L, user("alice", Role.AUTHOR));
        draft.setVisible(false);
        when(repository.findById(1L)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.getForView(1L, null))
                .isInstanceOf(ArticleNotFoundException.class);
    }

    @Test
    @DisplayName("Гость видит опубликованную")
    void guestSeesVisible() {
        Article a = article(1L, user("alice", Role.AUTHOR));
        a.setVisible(true);
        when(repository.findById(1L)).thenReturn(Optional.of(a));

        assertThat(service.getForView(1L, null)).isSameAs(a);
    }
}