package com.liran.p2pwallet.controller;


import com.liran.p2pwallet.dto.request.CreateWalletRequest;
import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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
            UriComponentsBuilder uriBuider
            ){
        WalletResponse walletResponse=walletService.createWallet(request);
        URI uri = uriBuider.path("/api/wallets/{id}").buildAndExpand(walletResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(walletResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> getWalletById(
            @PathVariable Long id
    ){
        WalletResponse walletResponse = walletService.getWalletById(id);
        return ResponseEntity.ok(walletResponse);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<WalletResponse>> getWalletsByUserId(
            @PathVariable Long userId
    ){
        return ResponseEntity.ok(walletService.getWalletsByUserId(userId));
    }



}
