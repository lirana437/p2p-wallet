package com.liran.p2pwallet.controller;


import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.response.LedgerEntryResponse;
import com.liran.p2pwallet.dto.response.TransferResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.WalletRepository;
import com.liran.p2pwallet.service.FxService;
import com.liran.p2pwallet.service.TransferService;
import com.liran.p2pwallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transferService;
    private final FxService fxService;


    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(
           @Valid @RequestBody CreateTransferRequest request,
           @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            UriComponentsBuilder uriBuilder,
           @AuthenticationPrincipal User currentUser
    ){
        TransferResponse transferResponse = transferService.createTransfer(request,idempotencyKey,currentUser);
        URI uri = uriBuilder.path("/api/transfers/{id}").buildAndExpand(transferResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(transferResponse);
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransferResponse> deposit(
            @Valid @RequestBody DepositRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            UriComponentsBuilder uriBuilder,
            @AuthenticationPrincipal User currentUser
            ){
        TransferResponse transferResponse =transferService.deposit(request,idempotencyKey, currentUser);
        URI uri = uriBuilder.path("/api/transfers/{id}").buildAndExpand(transferResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(transferResponse);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferResponse> getTransferById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ){
        TransferResponse transferResponse = transferService.getTransferById(id, currentUser);
        return ResponseEntity.ok(transferResponse);
    }

    @GetMapping("/wallet/{walletId}")
    public ResponseEntity<List<TransferResponse>> getTransfersByWalletId(
            @PathVariable Long walletId,
            @AuthenticationPrincipal User currentUser
    ){
        List<TransferResponse> list = transferService.getTransfersByWalletId(walletId, currentUser);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/wallet/{walletId}/ledger")
    public ResponseEntity<List<LedgerEntryResponse>> getLedgerEntriesByWalletId(
            @PathVariable Long walletId,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(transferService.getLedgerEntriesByWalletId(walletId, currentUser));
    }

    @GetMapping("/fx-rate")
    public ResponseEntity<BigDecimal> getExchangeRate(
            @RequestParam Currency from,
            @RequestParam Currency to
            ){
        return ResponseEntity.ok(fxService.getExchangeRate(from,to));
    }


}
