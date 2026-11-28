package com.liran.p2pwallet.service;

import com.liran.p2pwallet.dto.request.CreateWalletRequest;
import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.exception.DuplicateResourceException;
import com.liran.p2pwallet.exception.ResourceNotFoundException;
import com.liran.p2pwallet.repository.UserRepository;
import com.liran.p2pwallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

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
    public WalletResponse createWallet(CreateWalletRequest createWalletRequest){
        User user = userRepository.findById(createWalletRequest.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + createWalletRequest.getUserId()));

        if(walletRepository.existsByUserIdAndCurrency(createWalletRequest.getUserId(),createWalletRequest.getCurrency())){
            throw new DuplicateResourceException("User already has a wallet for currency: " + createWalletRequest.getCurrency());
        }
        Wallet wallet= mapToEntity(createWalletRequest,user);
        Wallet savedWallet = walletRepository.save(wallet);
        WalletResponse walletResponse= mapToResponse(savedWallet);
        return walletResponse;

    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletById(Long id){
        WalletResponse walletResponse = mapToResponse(walletRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with id: " + id)));
        return walletResponse;
    }

    @Transactional(readOnly = true)
    public List<WalletResponse> getWalletsByUserId(Long userId){
        if(!userRepository.existsById(userId)){
            throw new ResourceNotFoundException("User not found with id: "+userId);
        }
        return walletRepository.getWalletsByUserId(userId)
                .stream().map(this::mapToResponse).toList();

    }
}
