package br.com.zenon.fraud;

import java.util.List;
import java.util.Optional;

public class DBMain {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";
    private static final int LINES_TO_LOAD = 10_000;
    private static final String EXISTING_CLIENT = "C1231006815";
    private static final String MISSING_CLIENT = "C12345";

    public static void main(String[] args) {
        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.read(PAYSIM_CSV, LINES_TO_LOAD);

        TransactionSQLRepository repository = new TransactionSQLRepository();

        long started = System.nanoTime();
        for (Transaction transaction : transactions) {
            repository.save(transaction);
        }
        repository.commit();
        long elapsedNanos = System.nanoTime() - started;
        System.out.printf("Inseridas %d transacoes em %.3f s%n",
                transactions.size(), elapsedNanos / 1_000_000_000.0);

        printSearch(repository, EXISTING_CLIENT);
        printSearch(repository, MISSING_CLIENT);
    }

    private static void printSearch(TransactionRepository repository, String originName) {
        Optional<Transaction> found = repository.findByOriginName(originName);
        System.out.println(found
                .map(Transaction::toString)
                .orElse("Transação não encontrada para o cliente " + originName));
    }
}
