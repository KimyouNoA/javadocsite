package com.vasyan.documentation.docs.article;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;

/*
Article - класс сущности для базы данных. (id, title, content, author_id, created_at, updated_at, visible)
 */
@Entity
@Table(name = "articles")
@Getter @Setter
@NoArgsConstructor
public class Article {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column(nullable = false)
    private String content;

    @Column(nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Long author;

    @Column(nullable = false)
    @CreationTimestamp
    private Instant created_at;

    @UpdateTimestamp
    private Instant updated_at;

    @Column(nullable = false)
    private boolean visible = false;
}
