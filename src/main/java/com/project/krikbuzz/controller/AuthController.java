package com.project.krikbuzz.controller;

import com.project.krikbuzz.service.AuthService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    record SignupRequest(String email, String password, String name) {}
    record LoginRequest(String email, String password) {}

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/signup")
    public AuthService.AuthResponse signup(@RequestBody SignupRequest r) {
        return auth.signup(r.email(), r.password(), r.name());
    }

    @PostMapping("/login")
    public AuthService.AuthResponse login(@RequestBody LoginRequest r) {
        return auth.login(r.email(), r.password());
    }
}