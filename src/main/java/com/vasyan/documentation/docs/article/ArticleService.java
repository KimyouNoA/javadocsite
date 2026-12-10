package com.vasyan.documentation.docs.article;

import com.vasyan.documentation.docs.article.dto.ArticleForm;
import com.vasyan.documentation.docs.common.exception.ArticleNotFoundException;
import com.vasyan.documentation.docs.common.util.HtmlSanitizerUtil;
import com.vasyan.documentation.docs.user.Role;
import com.vasyan.documentation.docs.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final HtmlSanitizerUtil sanitizer;

    @Transactional(readOnly = true)
    public Page<Article> listPublic(Pageable pageable) {
        return articleRepository.findByVisibleTrueOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Article getForView(Long id, User currentUser) {
        if (currentUser == null) {
            return articleRepository.findById(id)
                    .filter(Article::isVisible)
                    .orElseThrow(() -> new ArticleNotFoundException(id));
        }
        return articleRepository.findVisibleOrOwnedById(id, currentUser.getUsername())
                .orElseThrow(() -> new ArticleNotFoundException(id));
    }

    @Transactional
    public Article create(ArticleForm form, User author) {
        if (!canCreate(author)) {
            throw new AccessDeniedException("Нужна роль AUTHOR или ADMIN");
        }
        Article article = new Article();
        article.setAuthor(author);
        applyForm(article, form);
        return articleRepository.save(article);
    }

    @Transactional
    public Article update(Long id, ArticleForm form, User currentUser) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ArticleNotFoundException(id));
        if (!canEdit(article, currentUser)) {
            throw new AccessDeniedException("Нельзя редактировать чужую статью");
        }
        applyForm(article, form);
        return article;
    }

    @Transactional
    public void delete(Long id, User currentUser) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ArticleNotFoundException(id));
        if (!canEdit(article, currentUser)) {
            throw new AccessDeniedException("Нельзя удалять чужую статью");
        }
        articleRepository.delete(article);
    }

    public boolean canCreate(User currentUser) {
        if (currentUser == null) return false;
        Role r = currentUser.getRole();
        return r == Role.AUTHOR || r == Role.ADMIN;
    }

    public boolean canEdit(Article article, User currentUser) {
        if (currentUser == null) return false;
        Role r = currentUser.getRole();
        if (r == Role.ADMIN) return true;
        if (r == Role.AUTHOR
                && article.getAuthor().getUsername().equals(currentUser.getUsername())) {
            return true;
        }
        return false;
    }

    private void applyForm(Article article, ArticleForm form) {
        article.setTitle(form.getTitle().trim());
        String cleaned = sanitizer.sanitize(form.getContent());
        if (cleaned.isBlank()) {
            throw new IllegalArgumentException("После очистки HTML статья пустая");
        }
        article.setContent(cleaned);
        article.setVisible(form.isVisible());
    }
}