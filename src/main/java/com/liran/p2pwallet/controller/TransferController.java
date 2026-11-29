package com.liran.p2pwallet.controller;


import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.response.TransferResponse;
import com.liran.p2pwallet.service.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("api/transfers")
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(
           @Valid @RequestBody CreateTransferRequest request,
            UriComponentsBuilder uriBuilder
    ){
        TransferResponse transferResponse = transferService.createTransfer(request);
        URI uri = uriBuilder.path("/api/transfers/{id}").buildAndExpand(transferResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(transferResponse);
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransferResponse> deposit(
            @Valid @RequestBody DepositRequest request,
            UriComponentsBuilder uriBuilder
            ){
        TransferResponse transferResponse =transferService.deposit(request);
        URI uri = uriBuilder.path("/api/transfers/{id}").buildAndExpand(transferResponse.getId()).toUri();
        return ResponseEntity.created(uri).body(transferResponse);
    }

    @GetMapping("{id}")
    public ResponseEntity<TransferResponse> getTransferById(
            @PathVariable Long id
    ){
        TransferResponse transferResponse = transferService.getTransferById(id);
        return ResponseEntity.ok(transferResponse);
    }

    @GetMapping("wallet/{walletId}")
    public ResponseEntity<List<TransferResponse>> getTransfersByWalletId(
            @PathVariable Long walletId
    ){
        List<TransferResponse> list = transferService.getTransfersByWalletId(walletId);
        return ResponseEntity.ok(list);
    }


}
