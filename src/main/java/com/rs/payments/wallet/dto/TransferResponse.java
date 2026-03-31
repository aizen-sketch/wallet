package com.rs.payments.wallet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response containing transfer details")
public class TransferResponse {
    @Schema(description = "Transfer transaction ID", example = "b1f8e321-7c9b-46e2-8d1a-4f5a6b7c8d9e")
    private UUID transferId;

    @Schema(description = "ID of the wallet funds were transferred from")
    private UUID fromWalletId;

    @Schema(description = "ID of the wallet funds were transferred to")
    private UUID toWalletId;

    @Schema(description = "Amount transferred", example = "25.50")
    private BigDecimal amount;

    @Schema(description = "Message describing the transfer result")
    private String message;
}

