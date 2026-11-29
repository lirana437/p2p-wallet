package com.liran.p2pwallet.service;


import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.response.TransferResponse;
import com.liran.p2pwallet.entity.Transfer;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.TransferStatus;
import com.liran.p2pwallet.exception.InsufficientFundsException;
import com.liran.p2pwallet.exception.InvalidTransferException;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.TransferRepository;
import com.liran.p2pwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferService {
    private final TransferRepository transferRepository;
    private final WalletRepository walletRepository;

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
    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest request){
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
        TransferResponse transferResponse = mapToResponse(transferRepository.save(transfer));
        return transferResponse;
    }

    @Transactional
    public TransferResponse deposit(DepositRequest request){
        Wallet wallet = walletRepository.findByIdWithLock(request.getTargetWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + request.getTargetWalletId()));
        if (!wallet.getCurrency().equals(request.getCurrency())) {
            throw new InvalidTransferException("Currency mismatch between wallet and deposit request");
        }
        wallet.setBalance(wallet.getBalance().add(request.getAmount()));
        walletRepository.save(wallet);
        Transfer transfer = mapToEntity(request, wallet);
        transfer.setStatus(TransferStatus.COMPLETED);
        TransferResponse transferResponse = mapToResponse(transferRepository.save(transfer));
        return transferResponse;
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransferById(Long id){
        return mapToResponse(transferRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Transfer not found with id: " + id)));
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> getTransfersByWalletId(Long id){
        if(!walletRepository.existsById(id)){
            throw new ResourceNotFoundException("Wallet not found with id: "+id);
        }
        return transferRepository.findAllBySourceWalletIdOrTargetWalletIdOrderByCreatedAtDesc(id,id).stream().map(this::mapToResponse).toList();
    }

}
