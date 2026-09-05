package br.com.zenon.fraud;

import java.math.BigDecimal;

public record IngestionTotals(long totalTransactions, long totalFrauds, BigDecimal totalAmount) {
}
