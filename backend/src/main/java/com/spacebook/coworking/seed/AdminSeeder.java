package com.spacebook.coworking.seed;

import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class AdminSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final boolean enabled;
  private final String email;
  private final String password;
  private final String fullName;

  public AdminSeeder(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      @Value("${APP_SEED_ADMIN_ENABLED:false}") boolean enabled,
      @Value("${APP_SEED_ADMIN_EMAIL:admin@example.com}") String email,
      @Value("${APP_SEED_ADMIN_PASSWORD:password123}") String password,
      @Value("${APP_SEED_ADMIN_FULL_NAME:Local Admin}") String fullName
  ) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.enabled = enabled;
    this.email = email;
    this.password = password;
    this.fullName = fullName;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!enabled) {
      return;
    }

    String normalizedEmail = normalizeEmail(email);
    if (normalizedEmail == null) {
      throw new IllegalStateException("APP_SEED_ADMIN_EMAIL must not be blank when admin seeding is enabled");
    }
    if (password == null || password.isBlank()) {
      throw new IllegalStateException("APP_SEED_ADMIN_PASSWORD must not be blank when admin seeding is enabled");
    }

    if (userRepository.existsByEmail(normalizedEmail)) {
      log.info("Admin seed skipped because user already exists email={}", normalizedEmail);
      return;
    }

    String resolvedFullName = fullName == null || fullName.isBlank() ? "Local Admin" : fullName.trim();
    User admin = new User(
        resolvedFullName,
        normalizedEmail,
        passwordEncoder.encode(password),
        Role.ADMIN,
        UserStatus.ACTIVE
    );
    userRepository.save(admin);
    log.info("Admin seed created local admin email={}", normalizedEmail);
  }

  private String normalizeEmail(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim().toLowerCase(Locale.ROOT);
  }
}
