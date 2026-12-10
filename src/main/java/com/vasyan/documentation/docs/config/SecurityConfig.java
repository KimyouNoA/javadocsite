package com.vasyan.documentation.docs.config;

import com.vasyan.documentation.docs.security.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .userDetailsService(userDetailsService)
                .authorizeHttpRequests(auth -> auth
                        // публичное
                        .requestMatchers("/", "/login", "/register", "/access-denied",
                                "/css/**", "/js/**", "/images/**", "/error",
                                "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/articles", "/articles/{id:\\d+}").permitAll()
                        // только ADMIN
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // AUTHOR/ADMIN (URL-уровень — вторая линия обороны)
                        .requestMatchers(HttpMethod.GET, "/articles/new").hasAnyRole("AUTHOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/articles/*/edit").hasAnyRole("AUTHOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/articles/*/delete").hasAnyRole("AUTHOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/articles", "/articles/*").hasAnyRole("AUTHOR", "ADMIN")
                        // всё остальное — только аутентифицированным
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/articles", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((request, response, denied) ->
                                response.sendRedirect(request.getContextPath() + "/access-denied"))
                );
        return http.build();
    }
}