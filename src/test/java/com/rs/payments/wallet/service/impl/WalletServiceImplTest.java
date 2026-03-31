package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.dto.TransferRequest;
import com.rs.payments.wallet.exception.InvalidOperationException;
import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Transaction;
import com.rs.payments.wallet.model.TransactionType;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
import com.rs.payments.wallet.repository.UserRepository;
import com.rs.payments.wallet.repository.WalletRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private WalletServiceImpl walletService;

    @Test
    @DisplayName("Should create wallet for existing user")
    void shouldCreateWalletForExistingUser() {
        // Given
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(userRepository.save(user)).thenReturn(user);

        // When
        Wallet result = walletService.createWalletForUser(userId);

        // Then
        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.getBalance());
        verify(userRepository, times(1)).findById(userId);
        verify(walletRepository, times(1)).findByUserId(userId);
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Should throw exception when user not found")
    void shouldThrowExceptionWhenUserNotFound() {
        // Given
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.createWalletForUser(userId));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when user already has wallet")
    void shouldThrowExceptionWhenUserAlreadyHasWallet() {
        // Given
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        Wallet existingWallet = new Wallet();
        existingWallet.setId(walletId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(existingWallet));

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.createWalletForUser(userId));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should deposit funds successfully")
    void shouldDepositFundsSuccessfully() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal depositAmount = new BigDecimal("100.00");

        Wallet wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(new Transaction());

        // When
        Wallet result = walletService.deposit(walletId, depositAmount);

        // Then
        assertNotNull(result);
        assertEquals(depositAmount, result.getBalance());
        verify(walletRepository, times(1)).findById(walletId);
        verify(walletRepository, times(1)).save(wallet);
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw exception when deposit amount is invalid")
    void shouldThrowExceptionWhenDepositAmountInvalid() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal invalidAmount = BigDecimal.ZERO;

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.deposit(walletId, invalidAmount));
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when wallet not found for deposit")
    void shouldThrowExceptionWhenWalletNotFoundForDeposit() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal depositAmount = new BigDecimal("100.00");

        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.deposit(walletId, depositAmount));
    }

    @Test
    @DisplayName("Should withdraw funds successfully")
    void shouldWithdrawFundsSuccessfully() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal withdrawAmount = new BigDecimal("50.00");

        Wallet wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setBalance(new BigDecimal("100.00"));

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(new Transaction());

        // When
        Wallet result = walletService.withdraw(walletId, withdrawAmount);

        // Then
        assertNotNull(result);
        assertEquals(new BigDecimal("50.00"), result.getBalance());
        verify(walletRepository, times(1)).findById(walletId);
        verify(walletRepository, times(1)).save(wallet);
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw exception when insufficient funds for withdrawal")
    void shouldThrowExceptionWhenInsufficientFundsForWithdrawal() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal withdrawAmount = new BigDecimal("150.00");

        Wallet wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setBalance(new BigDecimal("100.00"));

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.withdraw(walletId, withdrawAmount));
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when withdrawal amount is invalid")
    void shouldThrowExceptionWhenWithdrawalAmountInvalid() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal invalidAmount = new BigDecimal("-50.00");

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.withdraw(walletId, invalidAmount));
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get wallet balance successfully")
    void shouldGetWalletBalanceSuccessfully() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal balance = new BigDecimal("250.00");

        Wallet wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setBalance(balance);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        // When
        Wallet result = walletService.getBalance(walletId);

        // Then
        assertNotNull(result);
        assertEquals(balance, result.getBalance());
        verify(walletRepository, times(1)).findById(walletId);
    }

    @Test
    @DisplayName("Should throw exception when wallet not found for balance inquiry")
    void shouldThrowExceptionWhenWalletNotFoundForBalanceInquiry() {
        // Given
        UUID walletId = UUID.randomUUID();

        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.getBalance(walletId));
    }

    @Test
    @DisplayName("Should transfer funds successfully")
    void shouldTransferFundsSuccessfully() {
        // Given
        UUID fromWalletId = UUID.randomUUID();
        UUID toWalletId = UUID.randomUUID();
        BigDecimal transferAmount = new BigDecimal("50.00");

        Wallet fromWallet = new Wallet();
        fromWallet.setId(fromWalletId);
        fromWallet.setBalance(new BigDecimal("100.00"));

        Wallet toWallet = new Wallet();
        toWallet.setId(toWalletId);
        toWallet.setBalance(BigDecimal.ZERO);

        TransferRequest request = new TransferRequest(fromWalletId, toWalletId, transferAmount);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));
        when(walletRepository.save(fromWallet)).thenReturn(fromWallet);
        when(walletRepository.save(toWallet)).thenReturn(toWallet);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(new Transaction());

        // When
        walletService.transfer(request);

        // Then
        assertEquals(new BigDecimal("50.00"), fromWallet.getBalance());
        assertEquals(transferAmount, toWallet.getBalance());
        verify(walletRepository, times(1)).findById(fromWalletId);
        verify(walletRepository, times(1)).findById(toWalletId);
        verify(walletRepository, times(2)).save(any(Wallet.class));
        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw exception when transfer amount is invalid")
    void shouldThrowExceptionWhenTransferAmountInvalid() {
        // Given
        UUID fromWalletId = UUID.randomUUID();
        UUID toWalletId = UUID.randomUUID();
        BigDecimal invalidAmount = BigDecimal.ZERO;

        TransferRequest request = new TransferRequest(fromWalletId, toWalletId, invalidAmount);

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.transfer(request));
    }

    @Test
    @DisplayName("Should throw exception when transfer to same wallet")
    void shouldThrowExceptionWhenTransferToSameWallet() {
        // Given
        UUID walletId = UUID.randomUUID();
        BigDecimal transferAmount = new BigDecimal("50.00");

        TransferRequest request = new TransferRequest(walletId, walletId, transferAmount);

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.transfer(request));
    }

    @Test
    @DisplayName("Should throw exception when source wallet not found for transfer")
    void shouldThrowExceptionWhenSourceWalletNotFoundForTransfer() {
        // Given
        UUID fromWalletId = UUID.randomUUID();
        UUID toWalletId = UUID.randomUUID();
        BigDecimal transferAmount = new BigDecimal("50.00");

        TransferRequest request = new TransferRequest(fromWalletId, toWalletId, transferAmount);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.transfer(request));
    }

    @Test
    @DisplayName("Should throw exception when destination wallet not found for transfer")
    void shouldThrowExceptionWhenDestinationWalletNotFoundForTransfer() {
        // Given
        UUID fromWalletId = UUID.randomUUID();
        UUID toWalletId = UUID.randomUUID();
        BigDecimal transferAmount = new BigDecimal("50.00");

        Wallet fromWallet = new Wallet();
        fromWallet.setId(fromWalletId);
        fromWallet.setBalance(new BigDecimal("100.00"));

        TransferRequest request = new TransferRequest(fromWalletId, toWalletId, transferAmount);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.transfer(request));
    }

    @Test
    @DisplayName("Should throw exception when insufficient funds for transfer")
    void shouldThrowExceptionWhenInsufficientFundsForTransfer() {
        // Given
        UUID fromWalletId = UUID.randomUUID();
        UUID toWalletId = UUID.randomUUID();
        BigDecimal transferAmount = new BigDecimal("150.00");

        Wallet fromWallet = new Wallet();
        fromWallet.setId(fromWalletId);
        fromWallet.setBalance(new BigDecimal("100.00"));

        Wallet toWallet = new Wallet();
        toWallet.setId(toWalletId);
        toWallet.setBalance(BigDecimal.ZERO);

        TransferRequest request = new TransferRequest(fromWalletId, toWalletId, transferAmount);

        when(walletRepository.findById(fromWalletId)).thenReturn(Optional.of(fromWallet));
        when(walletRepository.findById(toWalletId)).thenReturn(Optional.of(toWallet));

        // When & Then
        assertThrows(InvalidOperationException.class, () -> walletService.transfer(request));
        verify(walletRepository, never()).save(any());
    }
}
