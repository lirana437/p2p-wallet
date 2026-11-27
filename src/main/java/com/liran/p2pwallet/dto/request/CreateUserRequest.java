package com.liran.p2pwallet.dto.request;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
public class CreateUserRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max=255,message="Email must not exceed 255 characters")
    private String email;
    @NotBlank(message = "Password is required")
    @Size(min = 8,max=100,message = "Password must be between 8 and 100 characters")
    private String password;
    @NotBlank(message = "Full name is required")
    @Size(max=100,message = "Full name must not exceed 100 characters")
    private String fullName;
}
