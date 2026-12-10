package com.vasyan.documentation.docs.article;

import com.vasyan.documentation.docs.article.dto.ArticleForm;
import com.vasyan.documentation.docs.security.UserPrincipal;
import com.vasyan.documentation.docs.user.User;
import com.vasyan.documentation.docs.user.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;
    private final UserService userService;

    @GetMapping("/articles")
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<Article> articles = articleService.listPublic(PageRequest.of(page, 10));
        model.addAttribute("articles", articles);
        return "articles/list";
    }

    @GetMapping("/articles/{id}")
    public String view(@PathVariable Long id,
                       @AuthenticationPrincipal UserPrincipal principal,
                       Model model) {
        User current = principal == null
                ? null
                : userService.findByUsername(principal.getUsername());
        Article article = articleService.getForView(id, current);
        model.addAttribute("article", article);
        model.addAttribute("canEdit", current != null && articleService.canEdit(article, current));
        return "articles/view";
    }

    @GetMapping("/articles/new")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public String newForm(Model model) {
        model.addAttribute("articleForm", new ArticleForm());
        model.addAttribute("formTitle", "Новая статья");
        model.addAttribute("formAction", "/articles");
        return "articles/form";
    }

    @PostMapping("/articles")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public String create(@Valid @ModelAttribute("articleForm") ArticleForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal UserPrincipal principal,
                         Model model) {
        if (binding.hasErrors()) {
            return reRenderForm(model, "Новая статья", "/articles");
        }
        User author = userService.findByUsername(principal.getUsername());
        try {
            Article created = articleService.create(form, author);
            return "redirect:/articles/" + created.getId();
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("content", "content.empty", ex.getMessage());
            return reRenderForm(model, "Новая статья", "/articles");
        }
    }

    @GetMapping("/articles/{id}/edit")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public String editForm(@PathVariable Long id,
                           @AuthenticationPrincipal UserPrincipal principal,
                           Model model) {
        User current = userService.findByUsername(principal.getUsername());
        Article article = articleService.getForView(id, current);
        if (!articleService.canEdit(article, current)) {
            return "error/403";
        }
        ArticleForm form = new ArticleForm();
        form.setTitle(article.getTitle());
        form.setContent(article.getContent());
        form.setVisible(article.isVisible());
        model.addAttribute("articleForm", form);
        model.addAttribute("formTitle", "Редактирование");
        model.addAttribute("formAction", "/articles/" + id);
        return "articles/form";
    }

    @PostMapping("/articles/{id}")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("articleForm") ArticleForm form,
                         BindingResult binding,
                         @AuthenticationPrincipal UserPrincipal principal,
                         Model model) {
        if (binding.hasErrors()) {
            return reRenderForm(model, "Редактирование", "/articles/" + id);
        }
        User current = userService.findByUsername(principal.getUsername());
        try {
            articleService.update(id, form, current);
            return "redirect:/articles/" + id;
        } catch (IllegalArgumentException ex) {
            binding.rejectValue("content", "content.empty", ex.getMessage());
            return reRenderForm(model, "Редактирование", "/articles/" + id);
        }
    }

    @PostMapping("/articles/{id}/delete")
    @PreAuthorize("hasAnyRole('AUTHOR','ADMIN')")
    public String delete(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal) {
        User current = userService.findByUsername(principal.getUsername());
        articleService.delete(id, current);
        return "redirect:/articles";
    }

    private String reRenderForm(Model model, String title, String action) {
        model.addAttribute("formTitle", title);
        model.addAttribute("formAction", action);
        return "articles/form";
    }
}