package com.liran.p2pwallet.controller;

import com.liran.p2pwallet.dto.request.CreateUserRequest;
import com.liran.p2pwallet.dto.response.UserResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
        @Valid @RequestBody CreateUserRequest request,
        UriComponentsBuilder uriBuilder
        ){
        UserResponse userResponse = userService.createUser(request);
        URI uri=uriBuilder.path("/api/users/{id}").buildAndExpand(userResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(userResponse);
    }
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
