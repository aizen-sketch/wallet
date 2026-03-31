package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.dto.TransferRequest;
import com.rs.payments.wallet.dto.TransferResponse;
import com.rs.payments.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/transfers")
@Tag(name = "Transfer Management", description = "APIs for managing peer-to-peer transfers")
public class TransferController {

    private final WalletService walletService;

    public TransferController(WalletService walletService) {
        this.walletService = walletService;
    }

    @Operation(
            summary = "Transfer funds between wallets",
            description = "Atomically transfers funds from one wallet to another and creates transaction records.",
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Transfer successful",
                            content = @Content(schema = @Schema(implementation = TransferResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid amount, insufficient funds, or invalid wallet IDs"
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Wallet not found"
                    )
            }
    )
    @PostMapping
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        walletService.transfer(request);

        TransferResponse response = new TransferResponse();
        response.setTransferId(UUID.randomUUID());
        response.setFromWalletId(request.getFromWalletId());
        response.setToWalletId(request.getToWalletId());
        response.setAmount(request.getAmount());
        response.setMessage("Transfer completed successfully");

        return ResponseEntity
                .created(ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(response.getTransferId())
                        .toUri())
                .body(response);
    }
}

