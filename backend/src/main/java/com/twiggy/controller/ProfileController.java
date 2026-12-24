package com.twiggy.controller;

import com.twiggy.dto.ProfileInput;
import com.twiggy.dto.ProfileResponse;
import com.twiggy.service.CurrentUser;
import com.twiggy.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class ProfileController {
    private final CurrentUser currentUser;
    private final UserService users;

    public ProfileController(CurrentUser currentUser, UserService users) {
        this.currentUser = currentUser;
        this.users = users;
    }

    @GetMapping
    public ProfileResponse get() {
        return ProfileResponse.from(currentUser.get());
    }

    @PutMapping
    public ProfileResponse update(@RequestBody ProfileInput profile) {
        return ProfileResponse.from(users.updateProfile(currentUser.get(), profile));
    }
}
