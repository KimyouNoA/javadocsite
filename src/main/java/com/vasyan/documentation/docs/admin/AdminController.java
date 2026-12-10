package com.vasyan.documentation.docs.admin;

import com.vasyan.documentation.docs.user.Role;
import com.vasyan.documentation.docs.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @PostMapping("/users/{id}/promote")
    public String promote(@PathVariable Long id) {
        userService.changeRole(id, Role.AUTHOR);
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/demote")
    public String demote(@PathVariable Long id) {
        userService.changeRole(id, Role.OBSERVER);
        return "redirect:/admin/users";
    }
}