package com.vasyan.documentation.docs.article;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Pageable;
import java.nio.file.AccessDeniedException;

/*
ArticleService - класс бизнес-логики и вызова санитайзера.
 */
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;

    @Transactional(readOnly = true)
    public Page<Article> listPublic(Pageable pageable) {
        return articleRepository.findByVisibleTrueOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Article getForView(Long id, String currentUsername){
        if (currentUsername == null){
            return articleRepository.findById(id)
                    .filter(Article::isVisible)
                    .orElseThrow(() -> new ArticleNotFoundException(id));
        }
        return articleRepository.findVisibleOrOwnedById(id, currentUsername)
                .orElseThrow(() -> new ArticleNotFoundException(id));
    }

    @Transactional
    public void update(Long id, Article form, String currentAuthor, boolean isEditor){
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ArticleNotFoundException(id));

        boolean isOwner = article.getAuthor().getUsername().equals(currentAuthor);
        if (!isOwner && !isEditor){
            throw new AccessDeniedException("Нельзя редактировать чужую статью");
        }

        article.setTitle(form.getTitle());
        article.setContent(sanitizer.sanitize(form.getContent()));
    }
}
