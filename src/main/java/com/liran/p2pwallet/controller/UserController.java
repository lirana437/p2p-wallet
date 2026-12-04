package com.liran.p2pwallet.controller;

import com.liran.p2pwallet.dto.response.UserResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;


    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(userService.getUserById(currentUser.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ){
        if (!currentUser.getId().equals(id)) {
            throw new AccessDeniedException("You are not authorized to view this profile");
        }
        UserResponse userResponse=userService.getUserById(id);
        return ResponseEntity.ok(userResponse);
    }
}
