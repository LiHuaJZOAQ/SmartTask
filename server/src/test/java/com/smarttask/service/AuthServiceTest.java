package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.AuthResponse;
import com.smarttask.dto.LoginRequest;
import com.smarttask.dto.RegisterRequest;
import com.smarttask.dto.UserDTO;
import com.smarttask.entity.User;
import com.smarttask.exception.InvalidCredentialsException;
import com.smarttask.exception.WeakPasswordException;
import com.smarttask.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final BCryptPasswordEncoder REAL_ENCODER = new BCryptPasswordEncoder(4);
    private static final String VALID_HASH = REAL_ENCODER.encode("StrongP@ss1");

    @Mock private UserMapper userMapper;

    private AuthServiceImpl authService;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userMapper, REAL_ENCODER);
    }

    private User user(Long id, String username, String email, String passwordHash) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        return user;
    }

    @Nested
    @DisplayName("register")
    class RegisterTests {

        @Test
        @DisplayName("should register new user")
        void registerSuccess() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("newuser@example.com");
            request.setPassword("StrongP@ss1");

            when(userMapper.exists(any())).thenReturn(false);
            when(userMapper.insert(any())).thenReturn(1);

            AuthResponse response = authService.register(request);

            assertThat(response.getUser()).isNotNull();
            assertThat(response.getUser().getUsername()).isEqualTo("newuser");
            verify(userMapper).insert(any(User.class));
        }

        @Test
        @DisplayName("should reject duplicate username")
        void duplicateUsername() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("existing");
            request.setEmail("new@example.com");
            request.setPassword("StrongP@ss1");

            when(userMapper.exists(any())).thenReturn(true);

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessage("Username already exists");

            verify(userMapper, never()).insert(any());
        }

        @Test
        @DisplayName("should reject duplicate email")
        void duplicateEmail() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("existing@example.com");
            request.setPassword("StrongP@ss1");

            when(userMapper.exists(any())).thenReturn(false, true);

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessage("Email already exists");

            verify(userMapper, never()).insert(any());
        }

        @Test
        @DisplayName("should reject weak password - too short")
        void weakPasswordTooShort() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@example.com");
            request.setPassword("Ab1@");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class);
        }

        @Test
        @DisplayName("should reject weak password - no uppercase")
        void weakPasswordNoUpper() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@example.com");
            request.setPassword("strongpass1@");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("uppercase");
        }

        @Test
        @DisplayName("should reject weak password - no lowercase")
        void weakPasswordNoLower() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@example.com");
            request.setPassword("STRONGPASS1@");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("lowercase");
        }

        @Test
        @DisplayName("should reject weak password - no digit")
        void weakPasswordNoDigit() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@example.com");
            request.setPassword("StrongPass@");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("digit");
        }

        @Test
        @DisplayName("should reject weak password - no special char")
        void weakPasswordNoSpecial() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("newuser");
            request.setEmail("new@example.com");
            request.setPassword("StrongPass1");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("special");
        }

        @Test
        @DisplayName("should reject password containing username")
        void weakPasswordContainsUsername() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("myuser");
            request.setEmail("new@example.com");
            request.setPassword("myuserP@ss1");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("username");
        }

        @Test
        @DisplayName("should reject password containing email")
        void weakPasswordContainsEmail() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("myuser");
            request.setEmail("test@example.com");
            request.setPassword("test@example.comP@ss1");

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("email");
        }

        @Test
        @DisplayName("should reject password too long")
        void weakPasswordTooLong() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("user");
            request.setEmail("user@example.com");
            request.setPassword("A" + "a1@".repeat(40));

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(WeakPasswordException.class)
                    .hasMessageContaining("100 characters");
        }

        @Test
        @DisplayName("should store password with BCrypt hash")
        void bcryptHash() {
            RegisterRequest request = new RegisterRequest();
            request.setUsername("bcryptuser");
            request.setEmail("bcrypt@example.com");
            request.setPassword("StrongP@ss1");

            when(userMapper.exists(any())).thenReturn(false);
            when(userMapper.insert(any())).thenAnswer(invocation -> {
                User u = invocation.getArgument(0);
                assertThat(u.getPasswordHash()).startsWith("$2");
                return 1;
            });

            authService.register(request);

            verify(userMapper).insert(argThat(u ->
                    u.getPasswordHash().startsWith("$2") &&
                    u.getPasswordHash().length() >= 60));
        }
    }

    @Nested
    @DisplayName("login")
    class LoginTests {

        @Test
        @DisplayName("should log in with valid credentials")
        void validLogin() {
            String rawPassword = "StrongP@ss1";

            LoginRequest request = new LoginRequest();
            request.setUsernameOrEmail("validuser");
            request.setPassword(rawPassword);

            User user = user(1L, "validuser", "valid@example.com", VALID_HASH);

            when(userMapper.selectOne(any())).thenReturn(user);

            AuthResponse response = authService.login(request);

            assertThat(response.getUser()).isNotNull();
        }

        @Test
        @DisplayName("should reject invalid credentials")
        void invalidCredentials() {
            LoginRequest request = new LoginRequest();
            request.setUsernameOrEmail("unknown");
            request.setPassword("WrongP@ss1");

            when(userMapper.selectOne(any())).thenReturn(null);

            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessage("Invalid username or password");
        }

        @Test
        @DisplayName("should login by username or email")
        void loginByUsernameOrEmail() {
            User user = user(2L, "emaillogin", "emailuser@example.com", VALID_HASH);
            when(userMapper.selectOne(any())).thenReturn(user);

            AuthResponse response = authService.login(
                    new LoginRequest("emailuser@example.com", "StrongP@ss1"));

            assertThat(response.getUser().getUsername()).isEqualTo("emaillogin");
        }

        @Test
        @DisplayName("should return user for getCurrentUser")
        void getCurrentUser() {
            User user = user(1L, "currentuser", "current@example.com", "hash");
            when(userMapper.selectById(1L)).thenReturn(user);

            UserDTO result = authService.getCurrentUser(1L);

            assertThat(result.getUsername()).isEqualTo("currentuser");
        }
    }
}
