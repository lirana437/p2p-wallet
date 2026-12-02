package com.liran.p2pwallet.service;
import com.liran.p2pwallet.dto.request.CreateTransferRequest;
import com.liran.p2pwallet.entity.User;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.Currency;
import com.liran.p2pwallet.exception.InsufficientFundsException;
import com.liran.p2pwallet.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferConcurrencyTest {
    @Autowired
    private TransferService transferService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @BeforeEach
    void cleanDatabase() {
        idempotencyKeyRepository.deleteAll();
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        walletRepository.deleteAll();
        userRepository.deleteAll();
    }
    @Test
    void concurrentTransfers_SameSourceWallet_PreventsDoubleSpending() throws InterruptedException {
        User sender = userRepository.save(User.builder()
                .email("sender-" + UUID.randomUUID() + "@test.com")
                .fullName("Sender User")
                .password("hashed")
                .build());
        User receiver = userRepository.save(User.builder()
                .email("receiver-" + UUID.randomUUID() + "@test.com")
                .fullName("Receiver User")
                .password("hashed")
                .build());

        Wallet source = walletRepository.save(Wallet.builder()
                .user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build());
        Wallet target = walletRepository.save(Wallet.builder()
                .user(receiver).currency(Currency.ILS).balance(new BigDecimal("0.00")).build());

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger insufficientFundsCount = new AtomicInteger(0);
        AtomicInteger unexpectedErrors = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    transferService.createTransfer(
                            new CreateTransferRequest(source.getId(), target.getId(), new BigDecimal("100.00"), Currency.ILS),
                            null,
                            sender
                    );
                    successCount.incrementAndGet();
                } catch (InsufficientFundsException e) {
                    insufficientFundsCount.incrementAndGet();
                } catch (Exception e) {
                    unexpectedErrors.incrementAndGet();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));


        Wallet updatedSource = walletRepository.findById(source.getId()).orElseThrow();
        Wallet updatedTarget = walletRepository.findById(target.getId()).orElseThrow();

        assertEquals(5, successCount.get());
        assertEquals(5, insufficientFundsCount.get());
        assertEquals(0, new BigDecimal("0.00").compareTo(updatedSource.getBalance()));
        assertEquals(0, new BigDecimal("500.00").compareTo(updatedTarget.getBalance()));
    }

    @Test
    void concurrentBidirectionalTransfers_OppositeDirections_DoesNotDeadlock() throws InterruptedException{
        User sender = userRepository.save(User.builder()
                .email("sender-" + UUID.randomUUID() + "@test.com")
                .fullName("Sender User")
                .password("hashed")
                .build());
        User receiver = userRepository.save(User.builder()
                .email("receiver-" + UUID.randomUUID() + "@test.com")
                .fullName("Receiver User")
                .password("hashed")
                .build());

        Wallet wallet1 = walletRepository.save(Wallet.builder()
                .user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build());
        Wallet wallet2 = walletRepository.save(Wallet.builder()
                .user(receiver).currency(Currency.ILS).balance(new BigDecimal("500.00")).build());

        int threadCount =10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger unexpectedErrors = new AtomicInteger(0);
        for(int i=0;i<threadCount/2; i++){
            executor.submit(() ->{
                    readyLatch.countDown();
                    try{
                        startLatch.await();
                        transferService.createTransfer(
                        new CreateTransferRequest(wallet1.getId(), wallet2.getId(), new BigDecimal("100.00"), Currency.ILS),
                        null,
                                sender);
                    }
                    catch (Exception e) {
                        unexpectedErrors.incrementAndGet();
                    }
            });
        }
        for(int i=0;i<threadCount/2; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    transferService.createTransfer(
                            new CreateTransferRequest(wallet2.getId(), wallet1.getId(), new BigDecimal("100.00"), Currency.ILS),
                            null,
                            receiver);
                } catch (Exception e) {
                    unexpectedErrors.incrementAndGet();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS));

        assertEquals(0, unexpectedErrors.get());

        Wallet updatedWallet1 = walletRepository.findById(wallet1.getId()).orElseThrow();
        Wallet updatedWallet2 = walletRepository.findById(wallet2.getId()).orElseThrow();

        assertEquals(0, new BigDecimal("500.00").compareTo(updatedWallet1.getBalance()));
        assertEquals(0, new BigDecimal("500.00").compareTo(updatedWallet2.getBalance()));


    }

    @Test
    void concurrentTransfers_DuplicateIdempotencyKey_ExecutesOnlyOnce() throws InterruptedException{
        User sender = userRepository.save(User.builder()
                .email("sender-" + UUID.randomUUID() + "@test.com")
                .fullName("Sender User")
                .password("hashed")
                .build());
        User receiver = userRepository.save(User.builder()
                .email("receiver-" + UUID.randomUUID() + "@test.com")
                .fullName("Receiver User")
                .password("hashed")
                .build());

        Wallet wallet1 = walletRepository.save(Wallet.builder()
                .user(sender).currency(Currency.ILS).balance(new BigDecimal("500.00")).build());
        Wallet wallet2 = walletRepository.save(Wallet.builder()
                .user(receiver).currency(Currency.ILS).balance(new BigDecimal("500.00")).build());
        int threadCount = 5;
        ExecutorService executor= Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch= new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger unexpectedErrors = new AtomicInteger(0);
        Set<Long> returnedIds = ConcurrentHashMap.newKeySet();
        for(int i=0; i<threadCount;i++){
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    var response = transferService.createTransfer(new CreateTransferRequest(wallet1.getId(), wallet2.getId(), new BigDecimal("100"), Currency.ILS), "test1",sender);
                    returnedIds.add(response.getId());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    unexpectedErrors.incrementAndGet();
                }
            });
        }
        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        executor.awaitTermination(15,TimeUnit.SECONDS);

        assertEquals(0, unexpectedErrors.get());
        assertEquals(threadCount, successCount.get());
        assertEquals(1, returnedIds.size());
        assertEquals(1, transferRepository.count());

        Wallet updatedWallet1 = walletRepository.findById(wallet1.getId()).orElseThrow();
        Wallet updatedWallet2 = walletRepository.findById(wallet2.getId()).orElseThrow();

        assertEquals(0, new BigDecimal("400.00").compareTo(updatedWallet1.getBalance()));
        assertEquals(0, new BigDecimal("600.00").compareTo(updatedWallet2.getBalance()));

    }

}
