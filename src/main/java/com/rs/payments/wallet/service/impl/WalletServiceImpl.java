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
import com.rs.payments.wallet.service.WalletService;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class WalletServiceImpl implements WalletService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public WalletServiceImpl(UserRepository userRepository, WalletRepository walletRepository,
                            TransactionRepository transactionRepository) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    @Transactional
    public Wallet createWalletForUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (walletRepository.findByUserId(userId).isPresent()) {
            throw new InvalidOperationException("User already has a wallet");
        }

        Wallet wallet = new Wallet();
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setUser(user);

        user.setWallet(wallet);
        user = userRepository.save(user); // Cascade saves wallet
        return user.getWallet();
    }

    @Override
    @Transactional
    public Wallet deposit(UUID walletId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("Amount must be greater than 0");
        }

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        wallet.setBalance(wallet.getBalance().add(amount));
        wallet = walletRepository.save(wallet);

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setWallet(wallet);
        transaction.setAmount(amount);
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setDescription("Deposit of " + amount);
        transactionRepository.save(transaction);

        return wallet;
    }

    @Override
    @Transactional
    public Wallet withdraw(UUID walletId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("Amount must be greater than 0");
        }

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InvalidOperationException("Insufficient funds");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        wallet = walletRepository.save(wallet);

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setWallet(wallet);
        transaction.setAmount(amount);
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setTimestamp(LocalDateTime.now());
        transaction.setDescription("Withdrawal of " + amount);
        transactionRepository.save(transaction);

        return wallet;
    }

    @Override
    public Wallet getBalance(UUID walletId) {
        return walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));
    }

    @Override
    @Transactional
    public void transfer(TransferRequest transferRequest) {
        if (transferRequest.getAmount() == null || transferRequest.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("Amount must be greater than 0");
        }

        if (transferRequest.getFromWalletId().equals(transferRequest.getToWalletId())) {
            throw new InvalidOperationException("Cannot transfer to the same wallet");
        }

        Wallet fromWallet = walletRepository.findById(transferRequest.getFromWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Source wallet not found"));

        Wallet toWallet = walletRepository.findById(transferRequest.getToWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Destination wallet not found"));

        if (fromWallet.getBalance().compareTo(transferRequest.getAmount()) < 0) {
            throw new InvalidOperationException("Insufficient funds");
        }

        // Perform transfer
        fromWallet.setBalance(fromWallet.getBalance().subtract(transferRequest.getAmount()));
        toWallet.setBalance(toWallet.getBalance().add(transferRequest.getAmount()));

        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        // Create TRANSFER_OUT transaction
        Transaction transferOut = new Transaction();
        transferOut.setWallet(fromWallet);
        transferOut.setAmount(transferRequest.getAmount());
        transferOut.setType(TransactionType.TRANSFER_OUT);
        transferOut.setTimestamp(LocalDateTime.now());
        transferOut.setDescription("Transfer to wallet " + transferRequest.getToWalletId());
        transactionRepository.save(transferOut);

        // Create TRANSFER_IN transaction
        Transaction transferIn = new Transaction();
        transferIn.setWallet(toWallet);
        transferIn.setAmount(transferRequest.getAmount());
        transferIn.setType(TransactionType.TRANSFER_IN);
        transferIn.setTimestamp(LocalDateTime.now());
        transferIn.setDescription("Transfer from wallet " + transferRequest.getFromWalletId());
        transactionRepository.save(transferIn);
    }
}