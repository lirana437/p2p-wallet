package com.liran.p2pwallet.service;

import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.dto.request.DepositRequest;
import com.liran.p2pwallet.dto.response.TransferResponse;
import com.liran.p2pwallet.entity.*;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.entity.enums.TransferStatus;
import com.liran.p2pwallet.exception.InsufficientFundsException;
import com.liran.p2pwallet.exception.InvalidTransferException;
import com.liran.p2pwallet.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.when;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
public class TransferServiceTest {
    @Mock
    private TransferRepository transferRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private TransferService transferService;

    @Test
    void createTransfer_ValidRequest_UpdatesBalancesAndCreatesLedgerEntries() {
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet sourceWallet = Wallet.builder()
                .id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build();
        Wallet targetWallet = Wallet.builder()
                .id(20L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("100.00")).build();

        CreateTransferRequest request = new CreateTransferRequest(10L,
                20L,
                new BigDecimal("150.00"),
                Currency.ILS);

        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(targetWallet));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> {
            Transfer t = invocation.getArgument(0);
            t.setId(99L);
            return t;
        });
        TransferResponse response = transferService.createTransfer(request, null,sender);

        assertNotNull(response);
        assertEquals(99L, response.getId());
        assertEquals(TransferStatus.COMPLETED, response.getStatus());
        assertEquals(new BigDecimal("350.00"), sourceWallet.getBalance());
        assertEquals(new BigDecimal("250.00"), targetWallet.getBalance());
        verify(ledgerEntryRepository, times(2)).save(any(LedgerEntry.class));
    }

    @Test
    void createTransfer_InsufficientFunds_ThrowsException(){
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet source = Wallet.builder().id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("150.00")).build();
        Wallet target = Wallet.builder().id(20L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("1000.00")).build();

        CreateTransferRequest request = new CreateTransferRequest(10L,20L,new BigDecimal("200.00"),Currency.ILS);

        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(source));
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(target));
        assertThrows(InsufficientFundsException.class, () -> transferService.createTransfer(request, null,sender));
        assertEquals(new BigDecimal("150.00"), source.getBalance());
        assertEquals(new BigDecimal("1000.00"), target.getBalance());
        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    @Test
    void createTransfer_SameWallet_ThrowsException(){
        User sender = User.builder().id(1L).build();
        Wallet source = Wallet.builder().id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("150.00")).build();
        CreateTransferRequest request = new CreateTransferRequest(10L,10L,new BigDecimal("200.00"),Currency.ILS);

        assertThrows(InvalidTransferException.class, () -> transferService.createTransfer(request,null,sender));

        verifyNoInteractions(walletRepository);
        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());

    }


    @Test
    void createTransfer_CurrencyMismatch_ThrowsException(){
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet source = Wallet.builder().id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build();
        Wallet target = Wallet.builder().id(20L).user(receiver).currency(Currency.USD).balance(new BigDecimal("1000.00")).build();

        CreateTransferRequest request = new CreateTransferRequest(10L,20L,new BigDecimal("200.00"),Currency.ILS);

        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(source));
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(target));

        assertThrows(InvalidTransferException.class,() -> transferService.createTransfer(request,null,sender));
        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());

    }

    @Test
    void createTransfer_DuplicateIdempotencyKey_ReturnsCachedResponseWithoutMovingMoney(){
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet source = Wallet.builder().id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build();
        Wallet target = Wallet.builder().id(20L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("1000.00")).build();
        CreateTransferRequest request = new CreateTransferRequest(10L,20L,new BigDecimal("200.00"),Currency.ILS);

        TransferResponse cachedResponse = TransferResponse.builder()
                .id(77L)
                .sourceWalletId(10L)
                .targetWalletId(20L)
                .amount(new BigDecimal("200.00"))
                .currency(Currency.ILS)
                .status(TransferStatus.COMPLETED)
                .build();
        IdempotencyKeyId keyId = new IdempotencyKeyId("test_1", 1L);
        IdempotencyKey existingKey = IdempotencyKey.builder()
                .id(keyId)
                .user(sender)
                .responsePayload(objectMapper.writeValueAsString(cachedResponse))
                .build();
        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(source));
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(target));
        when(idempotencyKeyRepository.findById(keyId)).thenReturn(Optional.of(existingKey));
        TransferResponse response = transferService.createTransfer(request, "test_1",sender);


        assertNotNull(response);
        assertEquals(77L, response.getId());
        assertEquals(new BigDecimal("500.00"), source.getBalance());
        assertEquals(new BigDecimal("1000.00"), target.getBalance());

        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
        verify(idempotencyKeyRepository, never()).save(any());
    }

    @Test
    void deposit_ValidRequest_IncreasesBalanceAndCreatesCreditEntry(){
        User receiver = User.builder().id(1L).build();
        Wallet target = Wallet.builder().id(10L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("500.00")).build();
        DepositRequest deposit = DepositRequest.builder().targetWalletId(10L).amount(new BigDecimal("500.00")).currency(Currency.ILS).build();
        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(target));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> {
            Transfer t = invocation.getArgument(0);
            t.setId(99L);
            return t;
        });
        TransferResponse response = transferService.deposit(deposit,null,receiver);

        assertNotNull(response);
        assertEquals(99L, response.getId());
        assertEquals(TransferStatus.COMPLETED, response.getStatus());
        assertEquals(new BigDecimal("1000.00"), target.getBalance());
        verify(ledgerEntryRepository, times(1)).save(any(LedgerEntry.class));
    }

    @Test
    void createTransfer_UnauthorizedUser_ThrowsAccessDeniedException(){
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet source = Wallet.builder().id(10L).user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build();
        Wallet target = Wallet.builder().id(20L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("1000.00")).build();
        CreateTransferRequest request = new CreateTransferRequest(20L,10L,new BigDecimal("200.00"),Currency.ILS);

        when(walletRepository.findByIdWithLock(10L)).thenReturn(Optional.of(source));
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(target));

        assertThrows(AccessDeniedException.class,() -> transferService.createTransfer(request,null,sender));
        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    @Test
    void deposit_UnauthorizedUser_ThrowsAccessDeniedException() {
        User sender = User.builder().id(1L).build();
        User receiver = User.builder().id(2L).build();

        Wallet target = Wallet.builder().id(20L).user(receiver).currency(Currency.ILS).balance(new BigDecimal("1000.00")).build();
        DepositRequest deposit = new DepositRequest(20L,new BigDecimal("200.00"),Currency.ILS);
        when(walletRepository.findByIdWithLock(20L)).thenReturn(Optional.of(target));
        assertThrows(AccessDeniedException.class,() -> transferService.deposit(deposit,null,sender));
        verify(transferRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }
}
