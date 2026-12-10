package com.vasyan.documentation.docs.common.util;

import lombok.RequiredArgsConstructor;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HtmlSanitizerUtil {

    private final PolicyFactory articlePolicyFactory;

    public String sanitize(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return articlePolicyFactory.sanitize(html);
    }
}