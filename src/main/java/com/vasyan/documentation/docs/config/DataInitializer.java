package com.vasyan.documentation.docs.config;

import com.vasyan.documentation.docs.article.Article;
import com.vasyan.documentation.docs.article.ArticleRepository;
import com.vasyan.documentation.docs.user.Role;
import com.vasyan.documentation.docs.user.User;
import com.vasyan.documentation.docs.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ArticleRepository articleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        User admin = userRepository.findByUsername("admin").orElse(null);
        if (admin == null) {
            admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            userRepository.save(admin);
        } else if (admin.getRole() != Role.ADMIN) {
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
        }

        if (articleRepository.count() == 0) {
            Article sample = new Article();
            sample.setAuthor(admin);
            sample.setTitle("Добро пожаловать");
            sample.setContent("<p>Это <b>первая</b> статья. HTML прошёл через OWASP-санитайзер.</p>");
            sample.setVisible(true);
            articleRepository.save(sample);
        }
    }
}