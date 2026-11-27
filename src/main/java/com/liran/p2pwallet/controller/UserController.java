package com.liran.p2pwallet.controller;

import com.liran.p2pwallet.dto.request.CreateUserRequest;
import com.liran.p2pwallet.dto.response.UserResponse;
import com.liran.p2pwallet.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id
    ){
        UserResponse userResponse=userService.getUserById(id);
        return ResponseEntity.ok(userResponse);
    }
}
