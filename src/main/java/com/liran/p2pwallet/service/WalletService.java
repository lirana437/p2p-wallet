package com.liran.p2pwallet.service;

import com.liran.p2pwallet.dto.request.CreateWalletRequest;
import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.exception.DuplicateResourceException;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final WalletRepository walletRepository;


    private Wallet mapToEntity(CreateWalletRequest createWalletRequest, User user){
        return Wallet.builder()
                .user(user)
                .currency(createWalletRequest.getCurrency())
                .build();

    }
    private WalletResponse mapToResponse(Wallet wallet){
        return WalletResponse.builder()
                .id(wallet.getId())
                .userId(wallet.getUser().getId())
                .currency(wallet.getCurrency())
                .balance(wallet.getBalance())
                .createdAt(wallet.getCreatedAt())
                .build();
    }

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest createWalletRequest, User currentUser){
        validateUser(createWalletRequest.getUserId(),currentUser,"You are not authorized to create a wallet for another user");
        if(walletRepository.existsByUserIdAndCurrency(createWalletRequest.getUserId(),createWalletRequest.getCurrency())){
            throw new DuplicateResourceException("User already has a wallet for currency: " + createWalletRequest.getCurrency());
        }
        Wallet wallet= mapToEntity(createWalletRequest,currentUser);
        Wallet savedWallet = walletRepository.save(wallet);
        WalletResponse walletResponse= mapToResponse(savedWallet);
        return walletResponse;

    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletById(Long id, User currentUser){
        Wallet wallet = walletRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + id));
        validateUser(wallet.getUser().getId(),currentUser,"You are not authorized to view this wallet");
        WalletResponse walletResponse = mapToResponse(wallet);
        return walletResponse;
    }

    @Transactional(readOnly = true)
    public List<WalletResponse> getWalletsByUserId(Long userId, User currentUser){
        validateUser(userId,currentUser,"You are not authorized to view wallets for another user");
        return walletRepository.getWalletsByUserId(userId)
                .stream().map(this::mapToResponse).toList();

    }

    private void validateUser(Long userId,User currentUser,String message){
        if(!currentUser.getId().equals(userId)){
            throw new AccessDeniedException(message);
        }
    }

    @Transactional(readOnly = true)
    public Currency getWalletCurrency(Long walletId){
        Wallet wallet = walletRepository.findById(walletId).orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id:" +walletId));
        return wallet.getCurrency();
    }
}
