package com.spacebook.coworking.auth;

import com.spacebook.coworking.auth.dto.AuthResponse;
import com.spacebook.coworking.auth.dto.LoginRequest;
import com.spacebook.coworking.auth.dto.RegisterRequest;
import com.spacebook.coworking.common.exception.EmailAlreadyExistsException;
import com.spacebook.coworking.common.exception.InvalidCredentialsException;
import com.spacebook.coworking.security.JwtService;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserResponse;
import com.spacebook.coworking.user.UserStatus;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final AuthenticationManager authenticationManager;

  public AuthService(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      AuthenticationManager authenticationManager
  ) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.authenticationManager = authenticationManager;
  }

  @Transactional
  public AuthResponse register(RegisterRequest request) {
    String email = normalizeEmail(request.email());

    if (userRepository.existsByEmail(email)) {
      throw new EmailAlreadyExistsException("Email is already registered");
    }

    User user = new User(
        request.fullName().trim(),
        email,
        passwordEncoder.encode(request.password()),
        Role.CUSTOMER,
        UserStatus.ACTIVE
    );

    User savedUser = userRepository.save(user);
    String accessToken = jwtService.generateToken(savedUser);

    return AuthResponse.bearer(accessToken, UserResponse.from(savedUser));
  }

  @Transactional(readOnly = true)
  public AuthResponse login(LoginRequest request) {
    String email = normalizeEmail(request.email());

    try {
      authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(email, request.password())
      );
    } catch (BadCredentialsException exception) {
      throw new InvalidCredentialsException("Email or password is incorrect");
    } catch (AuthenticationException exception) {
      throw new InvalidCredentialsException("Authentication failed");
    }

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new InvalidCredentialsException("Email or password is incorrect"));
    String accessToken = jwtService.generateToken(user);

    return AuthResponse.bearer(accessToken, UserResponse.from(user));
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
