package com.vasyan.documentation.docs.article;

import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.awt.print.Pageable;
import java.util.Optional;

/*
ArticleRepository - класс обработки JPA
 */
@NoArgsConstructor
public interface ArticleRepository
        extends JpaRepository<Article, Long> {

    @EntityGraph(attributePaths = "author")
    Page<Article> findByVisibleTrueOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Article> findByAuthorUsernameOrderByCreatedAtDesc(
            String username, Pageable pageable
    );

    @EntityGraph(attributePaths = "author")
    Optional<Article> findWithAuthorById(Long id);

    boolean existsByIdAndVisibleTrue(Long id);

    @Query("""
            SELECT a FROM Article a
            JOIN FETCH a.author
            WHERE a.id = :id
                AND (a.visible = true OR a.author.username = :username)
            """)
    Optional<Article> findVisibleOrOwnedById(
            @Param("id") Long id,
            @Param("username") String username
    );
}
