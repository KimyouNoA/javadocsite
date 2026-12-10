package com.vasyan.documentation.docs.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private UserRepository repository;
    private PasswordEncoder encoder;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UserService(repository, encoder);
    }

    @Test
    @DisplayName("Регистрация ставит роль OBSERVER и хеширует пароль")
    void registerCreatesObserverWithHashedPassword() {
        when(repository.existsByUsername("bob")).thenReturn(false);
        when(encoder.encode("secret")).thenReturn("$2a$hash");
        when(repository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User created = service.register("  Bob  ", "secret");

        assertThat(created.getUsername()).isEqualTo("bob"); // нормализовано
        assertThat(created.getPassword()).isEqualTo("$2a$hash");
        assertThat(created.getRole()).isEqualTo(Role.OBSERVER);
        assertThat(created.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Повторная регистрация → исключение")
    void registerRejectsDuplicate() {
        when(repository.existsByUsername("bob")).thenReturn(true);

        assertThatThrownBy(() -> service.register("bob", "secret"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    @DisplayName("findByUsername кидает исключение для несуществующего")
    void findByUsernameThrowsForUnknown() {
        when(repository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByUsername("ghost"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("changeRole обновляет роль")
    void changeRoleUpdatesRole() {
        User user = new User();
        user.setId(1L);
        user.setUsername("bob");
        user.setRole(Role.OBSERVER);
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        service.changeRole(1L, Role.AUTHOR);

        assertThat(user.getRole()).isEqualTo(Role.AUTHOR);
        verify(repository).findById(1L);
    }
}