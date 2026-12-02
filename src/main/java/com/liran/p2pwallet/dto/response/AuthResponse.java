package com.liran.p2pwallet.dto.response;

import lombok.*;




@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
public class AuthResponse {
    private String token;
    private Long userId;
    private String email;
    private String fullName;
}