package com.liran.p2pwallet.service;


import com.liran.p2pwallet.dto.request.CreateUserRequest;
import com.liran.p2pwallet.dto.request.LoginRequest;
import com.liran.p2pwallet.dto.response.AuthResponse;
import com.liran.p2pwallet.dto.response.UserResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final JwtService jwtService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(CreateUserRequest request){
        UserResponse userResponse=userService.createUser(request);
        User user=userRepository.findById(userResponse.getId()).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userResponse.getId()));
        String token = jwtService.generateToken(user);
        AuthResponse authResponse = AuthResponse.builder().token(token).userId(user.getId()).email(user.getEmail()).fullName(user.getFullName()).build();
        return authResponse;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request){
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(),request.getPassword()));
        User user=userRepository.findByEmail(request.getEmail()).orElseThrow(() -> new ResourceNotFoundException("User not found with email:" + request.getEmail()));
        String token = jwtService.generateToken(user);
        AuthResponse authResponse = AuthResponse.builder().token(token).userId(user.getId()).email(user.getEmail()).fullName(user.getFullName()).build();
        return authResponse;
    }
}
