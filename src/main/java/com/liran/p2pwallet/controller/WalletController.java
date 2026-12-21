package com.liran.p2pwallet.controller;


import com.liran.p2pwallet.dto.request.CreateWalletRequest;
import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(
            @Valid @RequestBody CreateWalletRequest request,
            UriComponentsBuilder uriBuilder,
            @AuthenticationPrincipal User currentUser
            ){
        WalletResponse walletResponse=walletService.createWallet(request,currentUser);
        URI uri = uriBuilder.path("/api/wallets/{id}").buildAndExpand(walletResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(walletResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> getWalletById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ){
        WalletResponse walletResponse = walletService.getWalletById(id, currentUser);
        return ResponseEntity.ok(walletResponse);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<WalletResponse>> getWalletsByUserId(
            @PathVariable Long userId,
            @AuthenticationPrincipal User currentUser
    ){
        return ResponseEntity.ok(walletService.getWalletsByUserId(userId, currentUser));
    }

    @GetMapping("/me")
    public ResponseEntity<List<WalletResponse>> getMyWallets(
            @AuthenticationPrincipal User currentUser
    ){
        return ResponseEntity.ok(walletService.getWalletsByUserId(currentUser.getId(), currentUser));
    }

    @GetMapping("/{id}/currency")
    public ResponseEntity<Currency> getWalletCurrency(
            @PathVariable Long id
    ){
        return ResponseEntity.ok(walletService.getWalletCurrency(id));
    }



}
