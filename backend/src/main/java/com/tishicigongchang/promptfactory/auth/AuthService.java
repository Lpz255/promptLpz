package com.tishicigongchang.promptfactory.auth;

import com.tishicigongchang.promptfactory.auth.dto.AuthResponse;
import com.tishicigongchang.promptfactory.auth.dto.LoginRequest;
import com.tishicigongchang.promptfactory.auth.dto.RegisterRequest;
import com.tishicigongchang.promptfactory.user.UserAccount;
import com.tishicigongchang.promptfactory.user.UserMapper;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final JwtTokenService jwtTokenService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserMapper userMapper, JwtTokenService jwtTokenService) {
        this.userMapper = userMapper;
        this.jwtTokenService = jwtTokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userMapper.findByUsername(request.username()) != null) {
            throw new IllegalArgumentException("username already exists");
        }
        userMapper.insert(new UserAccount(null, request.username(), passwordEncoder.encode(request.password())));
        UserAccount user = userMapper.findByUsername(request.username());
        return new AuthResponse(jwtTokenService.generateToken(user.id(), user.username()), user.username());
    }

    public AuthResponse login(LoginRequest request) {
        UserAccount user = userMapper.findByUsername(request.username());
        if (user == null || !passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw new BadCredentialsException("invalid username or password");
        }
        return new AuthResponse(jwtTokenService.generateToken(user.id(), user.username()), user.username());
    }

    public UserAccount loadUser(Long userId) {
        return userMapper.findById(userId);
    }
}
