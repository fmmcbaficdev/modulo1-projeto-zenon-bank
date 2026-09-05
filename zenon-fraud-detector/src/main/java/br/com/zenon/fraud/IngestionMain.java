package br.com.zenon.fraud;

import java.math.RoundingMode;
import java.util.List;

public class IngestionMain {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";

    public static void main(String[] args) {
        boolean virtualThreads = args.length > 0 && args[0].equalsIgnoreCase("virtual");
        int threads = virtualThreads
                ? Runtime.getRuntime().availableProcessors()
                : parseThreadCount(args);

        TransactionSQLRepository repository = new TransactionSQLRepository();
        EfficientTransactionIngestor ingestor = new EfficientTransactionIngestor(threads, virtualThreads);

        System.out.println("=== 10 mil transacoes em batch JDBC ===");
        repository.truncate();
        long batch10k = timed(() -> {
            List<Transaction> sample = new TransactionIngestor().read(PAYSIM_CSV, 10_000);
            repository.saveAll(sample);
        });
        System.out.printf("10 mil em lote: %.3f s%n", batch10k / 1_000_000_000.0);

        System.out.printf("=== Arquivo completo em lotes de %d (%s) ===%n",
                EfficientTransactionIngestor.BATCH_SIZE,
                virtualThreads ? "virtual threads" : threads + " platform threads");
        repository.truncate();
        long full = timed(() -> ingestor.readBatch(PAYSIM_CSV, repository::saveAll));
        System.out.printf("Arquivo completo: %.3f s%n", full / 1_000_000_000.0);

        IngestionTotals totals = repository.totals();
        System.out.println("Total de transacoes: " + totals.totalTransactions());
        System.out.println("Total de fraudes: " + totals.totalFrauds());
        System.out.println("Valor total transacionado: "
                + totals.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
    }

    private static int parseThreadCount(String[] args) {
        if (args.length > 0) {
            try {
                return Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                return Math.max(4, Runtime.getRuntime().availableProcessors());
            }
        }
        return Math.max(4, Runtime.getRuntime().availableProcessors());
    }

    private static long timed(Runnable action) {
        long started = System.nanoTime();
        action.run();
        return System.nanoTime() - started;
    }
}
