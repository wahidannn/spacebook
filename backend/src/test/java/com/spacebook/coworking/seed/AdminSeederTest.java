package com.spacebook.coworking.seed;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class AdminSeederTest {

  private final UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  @Test
  void createsAdminWhenEnabledAndEmailDoesNotExist() {
    when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
    AdminSeeder seeder = new AdminSeeder(
        userRepository,
        passwordEncoder,
        true,
        "ADMIN@Example.com",
        "password123",
        "Local Admin"
    );

    seeder.run(null);

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());

    User savedUser = userCaptor.getValue();
    assertThat(savedUser.getEmail()).isEqualTo("admin@example.com");
    assertThat(savedUser.getFullName()).isEqualTo("Local Admin");
    assertThat(savedUser.getRole()).isEqualTo(Role.ADMIN);
    assertThat(savedUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(savedUser.getPasswordHash()).isNotEqualTo("password123");
    assertThat(passwordEncoder.matches("password123", savedUser.getPasswordHash())).isTrue();
  }

  @Test
  void doesNotCreateDuplicateWhenEmailAlreadyExists() {
    when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);
    AdminSeeder seeder = new AdminSeeder(
        userRepository,
        passwordEncoder,
        true,
        "admin@example.com",
        "password123",
        "Local Admin"
    );

    seeder.run(null);

    verify(userRepository, never()).save(any(User.class));
  }

  @Test
  void doesNothingWhenDisabled() {
    AdminSeeder seeder = new AdminSeeder(
        userRepository,
        passwordEncoder,
        false,
        "admin@example.com",
        "password123",
        "Local Admin"
    );

    seeder.run(null);

    verify(userRepository, never()).existsByEmail("admin@example.com");
    verify(userRepository, never()).save(any(User.class));
  }
}
