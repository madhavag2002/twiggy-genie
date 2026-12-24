package com.twiggy.controller;

import com.twiggy.dto.LoginRequest;
import com.twiggy.dto.ProfileInput;
import com.twiggy.dto.SignupRequest;
import com.twiggy.dto.TokenResponse;
import com.twiggy.service.JwtService;
import com.twiggy.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    private final UserService users;
    private final JwtService jwt;

    public AuthController(UserService users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @PostMapping("/api/auth/signup")
    public TokenResponse signUp(@Valid @RequestBody SignupRequest request) {
        return new TokenResponse(jwt.issue(users.signUp(request).getId()));
    }

    @PostMapping("/api/auth/login")
    public TokenResponse logIn(@Valid @RequestBody LoginRequest request) {
        return new TokenResponse(jwt.issue(users.logIn(request).getId()));
    }

    @PostMapping("/api/eval/token")
    public TokenResponse evalToken(@RequestBody ProfileInput profile) {
        return new TokenResponse(jwt.issue(users.createEvalUser(profile).getId()));
    }
}
