package com.vasyan.documentation.docs.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlSanitizerUtilTest {

    private final PolicyFactory policy = Sanitizers.FORMATTING
            .and(Sanitizers.LINKS)
            .and(Sanitizers.BLOCKS)
            .and(Sanitizers.IMAGES);

    private final HtmlSanitizerUtil sanitizer = new HtmlSanitizerUtil(policy);

    @Test
    @DisplayName("Вырезает <script>")
    void removesScript() {
        String result = sanitizer.sanitize("<p>hello</p><script>alert(1)</script>");
        assertThat(result).doesNotContain("<script>");
        assertThat(result).contains("hello");
    }

    @Test
    @DisplayName("Вырезает inline-обработчики on*")
    void removesOnClickHandlers() {
        String result = sanitizer.sanitize("<p onclick=\"evil()\">text</p>");
        assertThat(result).doesNotContain("onclick");
        assertThat(result).contains("text");
    }

    @Test
    @DisplayName("Вырезает javascript: URL")
    void removesJavascriptUrl() {
        String result = sanitizer.sanitize("<a href=\"javascript:alert(1)\">x</a>");
        assertThat(result).doesNotContain("javascript:");
    }

    @Test
    @DisplayName("Сохраняет безопасное форматирование")
    void keepsSafeFormatting() {
        String result = sanitizer.sanitize("<p>a <b>bold</b> <i>ital</i></p>");
        assertThat(result).contains("<b>");
        assertThat(result).contains("<i>");
        assertThat(result).contains("<p>");
    }

    @Test
    @DisplayName("Сохраняет http-ссылки")
    void keepsHttpLinks() {
        String result = sanitizer.sanitize("<a href=\"https://example.com\">link</a>");
        assertThat(result).contains("https://example.com");
    }

    @Test
    @DisplayName("null и пустая строка → пустая строка")
    void handlesBlankInput() {
        assertThat(sanitizer.sanitize(null)).isEmpty();
        assertThat(sanitizer.sanitize("")).isEmpty();
        assertThat(sanitizer.sanitize("   ")).isEmpty();
    }
}