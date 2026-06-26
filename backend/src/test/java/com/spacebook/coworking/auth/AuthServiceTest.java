package com.spacebook.coworking.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.auth.dto.AuthResponse;
import com.spacebook.coworking.auth.dto.LoginRequest;
import com.spacebook.coworking.auth.dto.RegisterRequest;
import com.spacebook.coworking.common.exception.EmailAlreadyExistsException;
import com.spacebook.coworking.common.exception.InvalidCredentialsException;
import com.spacebook.coworking.security.JwtService;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @Mock
  private JwtService jwtService;

  @Mock
  private AuthenticationManager authenticationManager;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    authService = new AuthService(userRepository, passwordEncoder, jwtService, authenticationManager);
  }

  @Test
  void registerCreatesCustomerWithHashedPassword() {
    RegisterRequest request = new RegisterRequest("Jane Doe", "JANE@example.com", "Password123");
    when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
    when(passwordEncoder.encode("Password123")).thenReturn("hashed-password");
    when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

    AuthResponse response = authService.register(request);

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());
    User savedUser = userCaptor.getValue();

    assertThat(savedUser.getEmail()).isEqualTo("jane@example.com");
    assertThat(savedUser.getPasswordHash()).isEqualTo("hashed-password");
    assertThat(savedUser.getPasswordHash()).isNotEqualTo("Password123");
    assertThat(savedUser.getRole()).isEqualTo(Role.CUSTOMER);
    assertThat(savedUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(response.accessToken()).isEqualTo("jwt-token");
  }

  @Test
  void registerFailsWhenEmailAlreadyExists() {
    RegisterRequest request = new RegisterRequest("Jane Doe", "jane@example.com", "Password123");
    when(userRepository.existsByEmail("jane@example.com")).thenReturn(true);

    assertThatThrownBy(() -> authService.register(request))
        .isInstanceOf(EmailAlreadyExistsException.class)
        .hasMessage("Email is already registered");
  }

  @Test
  void loginReturnsJwtWhenCredentialsAreValid() {
    LoginRequest request = new LoginRequest("JANE@example.com", "Password123");
    User user = new User("Jane Doe", "jane@example.com", "hashed-password", Role.CUSTOMER, UserStatus.ACTIVE);

    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenReturn(new UsernamePasswordAuthenticationToken("jane@example.com", null));
    when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
    when(jwtService.generateToken(user)).thenReturn("jwt-token");

    AuthResponse response = authService.login(request);

    assertThat(response.accessToken()).isEqualTo("jwt-token");
    assertThat(response.tokenType()).isEqualTo("Bearer");
    assertThat(response.user().email()).isEqualTo("jane@example.com");
  }

  @Test
  void loginFailsWhenPasswordIsWrong() {
    LoginRequest request = new LoginRequest("jane@example.com", "wrong-password");
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Bad credentials"));

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(InvalidCredentialsException.class)
        .hasMessage("Email or password is incorrect");
  }
}
