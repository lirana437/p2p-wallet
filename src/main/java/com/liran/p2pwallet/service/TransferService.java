package com.liran.p2pwallet.service;


import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.response.LedgerEntryResponse;
import com.liran.p2pwallet.dto.response.TransferResponse;
import com.liran.p2pwallet.entity.*;
import com.liran.p2pwallet.entity.enums.EntryType;
import com.liran.p2pwallet.entity.enums.TransferStatus;
import com.liran.p2pwallet.exception.InsufficientFundsException;
import com.liran.p2pwallet.exception.InvalidTransferException;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.IdempotencyKeyRepository;
import com.liran.p2pwallet.repository.LedgerEntryRepository;
import com.liran.p2pwallet.repository.TransferRepository;
import com.liran.p2pwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TransferService {
    private final TransferRepository transferRepository;
    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    private TransferResponse mapToResponse(Transfer transfer){
        return TransferResponse.builder()
                .id(transfer.getId())
                .sourceWalletId(transfer.getSourceWallet() != null ? transfer.getSourceWallet().getId() : null)
                .targetWalletId(transfer.getTargetWallet().getId())
                .amount(transfer.getAmount())
                .currency(transfer.getCurrency())
                .status(transfer.getStatus())
                .createdAt(transfer.getCreatedAt())
                .build();
    }
    private LedgerEntryResponse mapToResponse(LedgerEntry ledgerEntry){
        return LedgerEntryResponse.builder()
                .id(ledgerEntry.getId())
                .walletId(ledgerEntry.getWallet().getId())
                .transferId(ledgerEntry.getTransfer().getId())
                .amount(ledgerEntry.getAmount())
                .entryType(ledgerEntry.getEntryType())
                .createdAt(ledgerEntry.getCreatedAt())
                .build();
    }

    private Transfer mapToEntity(CreateTransferRequest request, Wallet source, Wallet target){
        return Transfer.builder()
                .sourceWallet(source)
                .targetWallet(target)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .build();
    }
    private Transfer mapToEntity(DepositRequest request,Wallet target){
        return Transfer.builder()
                .sourceWallet(null)
                .targetWallet(target)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .build();
    }
    private LedgerEntry mapToEntity(Transfer transfer,Wallet wallet, EntryType entryType){
        return LedgerEntry.builder()
                .wallet(wallet)
                .transfer(transfer)
                .amount(transfer.getAmount())
                .entryType(entryType)
                .build();
    }

    private Optional<TransferResponse> findExistingResponse(String idempotencyKey, Long userId){
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        IdempotencyKeyId keyId = new IdempotencyKeyId(idempotencyKey, userId);
        return idempotencyKeyRepository.findById(keyId)
                .map(existing -> objectMapper.readValue(existing.getResponsePayload(), TransferResponse.class));
    }
    private void saveIdempotencyKey(String idempotencyKey, User user, TransferResponse response) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return;
        }
        IdempotencyKeyId keyId = new IdempotencyKeyId(idempotencyKey, user.getId());
        String payload = objectMapper.writeValueAsString(response);
        IdempotencyKey record = IdempotencyKey.builder()
                .id(keyId)
                .user(user)
                .responsePayload(payload)
                .build();
        idempotencyKeyRepository.save(record);
    }

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest request, String idempotencyKey, User currentUser){
        if (request.getSourceWalletId().equals(request.getTargetWalletId())) {
            throw new InvalidTransferException("Cannot transfer funds to the same wallet");
        }
        Long firstId =Math.min(request.getSourceWalletId(), request.getTargetWalletId());
        Wallet source;
        Wallet target;
        if(firstId.equals(request.getSourceWalletId())){
            source = walletRepository.findByIdWithLock(request.getSourceWalletId())
                    .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getSourceWalletId()));
            target = walletRepository.findByIdWithLock(request.getTargetWalletId())
                    .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getTargetWalletId()));
        }
        else{
            target = walletRepository.findByIdWithLock(request.getTargetWalletId())
                    .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getTargetWalletId()));
            source = walletRepository.findByIdWithLock(request.getSourceWalletId())
                    .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getSourceWalletId()));
        }
        validateWalletOwnership(source,currentUser,"You are not authorized to transfer from this wallet");
        Optional<TransferResponse> existingResponse = findExistingResponse(idempotencyKey, source.getUser().getId());
        if (existingResponse.isPresent()) {
            return existingResponse.get();
        }
        if (!source.getCurrency().equals(target.getCurrency()) || !source.getCurrency().equals(request.getCurrency())) {
            throw new InvalidTransferException("Currency mismatch between wallets and transfer request");
        }
        if(source.getBalance().compareTo(request.getAmount())< 0){
            throw new InsufficientFundsException("Wallet does not have enough funds");
        }
        source.setBalance(source.getBalance().subtract(request.getAmount()));
        target.setBalance(target.getBalance().add(request.getAmount()));
        walletRepository.save(source);
        walletRepository.save(target);
        Transfer transfer = mapToEntity(request,source,target);
        transfer.setStatus(TransferStatus.COMPLETED);
        Transfer savedTransfer =transferRepository.save(transfer);
        TransferResponse transferResponse = mapToResponse(savedTransfer);
        LedgerEntry ledgerEntrySource = mapToEntity(savedTransfer,savedTransfer.getSourceWallet(),EntryType.DEBIT);
        LedgerEntry ledgerEntryTarget = mapToEntity(savedTransfer,savedTransfer.getTargetWallet(),EntryType.CREDIT);
        ledgerEntryRepository.save(ledgerEntrySource);
        ledgerEntryRepository.save(ledgerEntryTarget);
        saveIdempotencyKey(idempotencyKey, source.getUser(), transferResponse);
        return transferResponse;
    }

    @Transactional
    public TransferResponse deposit(DepositRequest request, String idempotencyKey, User currentUser){
        Wallet wallet = walletRepository.findByIdWithLock(request.getTargetWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getTargetWalletId()));
        validateWalletOwnership(wallet,currentUser,"You are not authorized to deposit to this wallet");
        Optional<TransferResponse> existingResponse = findExistingResponse(idempotencyKey, wallet.getUser().getId());
        if (existingResponse.isPresent()) {
            return existingResponse.get();
        }
        if (!wallet.getCurrency().equals(request.getCurrency())) {
            throw new InvalidTransferException("Currency mismatch between wallet and deposit request");
        }
        wallet.setBalance(wallet.getBalance().add(request.getAmount()));
        walletRepository.save(wallet);
        Transfer transfer = mapToEntity(request, wallet);
        transfer.setStatus(TransferStatus.COMPLETED);
        Transfer savedTransfer =transferRepository.save(transfer);
        TransferResponse transferResponse = mapToResponse(savedTransfer);
        LedgerEntry ledgerEntry = mapToEntity(savedTransfer,transfer.getTargetWallet(),EntryType.CREDIT);
        ledgerEntryRepository.save(ledgerEntry);
        saveIdempotencyKey(idempotencyKey, wallet.getUser(), transferResponse);
        return transferResponse;
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransferById(Long id, User currentUser){
        Transfer transfer = transferRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Transfer not found with id: " + id));
        boolean isSourceOwner = transfer.getSourceWallet() != null && transfer.getSourceWallet().getUser().getId().equals(currentUser.getId());
        boolean isTargetOwner = transfer.getTargetWallet().getUser().getId().equals(currentUser.getId());
        if (!isSourceOwner && !isTargetOwner) {
            throw new AccessDeniedException("You are not authorized to view this transfer");
        }
        return mapToResponse(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> getTransfersByWalletId(Long id, User currentUser){
        Wallet wallet = walletRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + id));
        validateWalletOwnership(wallet,currentUser,"You do not own this wallet");
        return transferRepository.findAllBySourceWalletIdOrTargetWalletIdOrderByCreatedAtDesc(id,id).stream().map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> getLedgerEntriesByWalletId(Long walletId, User currentUser) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + walletId));
        validateWalletOwnership(wallet,currentUser,"You do not own this wallet");
        return ledgerEntryRepository.findAllByWalletIdOrderByCreatedAtDesc(walletId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void validateWalletOwnership(Wallet wallet, User currentUser,String message) {
        if (!wallet.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException(message);
        }
    }



}
