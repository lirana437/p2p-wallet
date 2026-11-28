package com.liran.p2pwallet.service;

import com.liran.p2pwallet.dto.request.CreateUserRequest;
import com.liran.p2pwallet.dto.response.UserResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.exception.DuplicateResourceException;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;


    private UserResponse mapToResponse(User user){
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
    }
    private User mapToEntity(CreateUserRequest request){
        return User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName()).build();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request){
        if(userRepository.existsByEmail(request.getEmail())){
            throw new DuplicateResourceException("Email already exists: " + request.getEmail());
        }
        User user = mapToEntity(request);
        User savedUser = userRepository.save(user);
        UserResponse userResponse=mapToResponse(savedUser);
        return userResponse;
    }
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        UserResponse userResponse=mapToResponse(user);
        return userResponse;
    }
}
