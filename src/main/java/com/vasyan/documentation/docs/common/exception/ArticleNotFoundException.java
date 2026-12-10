package com.vasyan.documentation.docs.common.exception;

public class ArticleNotFoundException extends RuntimeException {
    public ArticleNotFoundException(Long id) {
        super("Статья не найдена: " + id);
    }
}