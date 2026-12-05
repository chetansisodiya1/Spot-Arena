package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.Views;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UsersController {

    @GetMapping("/me")
    public Views.UserView me(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return user;
    }
}
