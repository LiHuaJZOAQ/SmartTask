package com.smarttask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smarttask.dto.*;
import com.smarttask.entity.User;
import com.smarttask.exception.InvalidCredentialsException;
import com.smarttask.exception.ResourceNotFoundException;
import com.smarttask.exception.WeakPasswordException;
import com.smarttask.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class AuthServiceImpl implements AuthService {
    
    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    @Autowired
    public AuthServiceImpl(UserMapper userMapper, BCryptPasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthServiceImpl(UserMapper userMapper) {
        this(userMapper, new BCryptPasswordEncoder(10));
    }
    
    // Password strength regex patterns
    private static final Pattern UPPER_CASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWER_CASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]");
    
    @Override
    public AuthResponse register(RegisterRequest request) {
        // Check if username or email already exists
        if (userMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()))) {
            throw new InvalidCredentialsException("Username already exists");
        }
        if (userMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, request.getEmail()))) {
            throw new InvalidCredentialsException("Email already exists");
        }
        
        // Validate password strength
        validatePasswordStrength(request.getPassword(), request.getUsername(), request.getEmail());
        
        // Create user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        
        userMapper.insert(user);
        
        return new AuthResponse(toDTO(user));
    }
    
    @Override
    public AuthResponse login(LoginRequest request) {
        // Find user by username or email
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsernameOrEmail())
                .or()
                .eq(User::getEmail, request.getUsernameOrEmail()));
        
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid username or password");
        }
        
        return new AuthResponse(toDTO(user));
    }
    
    @Override
    public UserDTO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }
        return toDTO(user);
    }
    
    private void validatePasswordStrength(String password, String username, String email) {
        if (password.length() < 8 || password.length() > 100) {
            throw new WeakPasswordException("Password must be between 8 and 100 characters");
        }
        if (!UPPER_CASE.matcher(password).find()) {
            throw new WeakPasswordException("Password must contain at least one uppercase letter");
        }
        if (!LOWER_CASE.matcher(password).find()) {
            throw new WeakPasswordException("Password must contain at least one lowercase letter");
        }
        if (!DIGIT.matcher(password).find()) {
            throw new WeakPasswordException("Password must contain at least one digit");
        }
        if (!SPECIAL.matcher(password).find()) {
            throw new WeakPasswordException("Password must contain at least one special character");
        }
        if (password.toLowerCase().contains(username.toLowerCase())) {
            throw new WeakPasswordException("Password cannot contain username");
        }
        if (password.toLowerCase().contains(email.toLowerCase())) {
            throw new WeakPasswordException("Password cannot contain email");
        }
    }
    
    private UserDTO toDTO(User user) {
        return new UserDTO(user.getId(), user.getUsername(), user.getEmail(), user.getCreatedAt());
    }
}