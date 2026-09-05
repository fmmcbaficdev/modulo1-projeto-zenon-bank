package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

public class Main {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";
    private static final int LINES_TO_LOAD = 50_000;

    public static void main(String[] args) {
        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.read(PAYSIM_CSV, LINES_TO_LOAD);
        FraudAnalyzer analyzer = new FraudAnalyzer(transactions);

        System.out.println("1. Total de Fraudes: " + analyzer.totalFrauds());

        System.out.println("2. Top 3 Fraudes de Maior Valor:");
        for (BigDecimal amount : analyzer.topFraudAmounts(3)) {
            System.out.println(formatAmount(amount));
        }

        System.out.println("3. Clientes Suspeitos:");
        for (String client : analyzer.topSuspiciousClients(5)) {
            System.out.println(client);
        }

        System.out.println("4. Prejuízo Total: " + formatAmount(analyzer.totalLoss()));

        System.out.println("5. Fraudes por Tipo:");
        for (Map.Entry<TransactionType, Long> entry : analyzer.fraudsByType().entrySet()) {
            System.out.println(" - " + entry.getKey() + ": " + entry.getValue());
        }
    }

    private static String formatAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
