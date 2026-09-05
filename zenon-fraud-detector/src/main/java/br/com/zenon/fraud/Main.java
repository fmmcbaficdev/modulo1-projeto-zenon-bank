package br.com.zenon.fraud;

import java.util.List;
import java.util.Optional;

public class Main {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";
    private static final int LINES_TO_LOAD = 100_000;
    private static final String EXISTING_CLIENT = "C1231006815";
    private static final String MISSING_CLIENT = "C12345";
    private static final String WORST_CASE_CLIENT = "C1868032458";

    public static void main(String[] args) {
        TransactionIngestor ingestor = new TransactionIngestor();
        List<Transaction> transactions = ingestor.read(PAYSIM_CSV, LINES_TO_LOAD);

        TransactionRepository listRepository = new TransactionListRepository(transactions);
        printSearch(listRepository, MISSING_CLIENT);
        printSearch(listRepository, EXISTING_CLIENT);

        long listNanos = measureLookup(listRepository, WORST_CASE_CLIENT);
        System.out.printf("List (pior caso %s): %d ns (%.3f ms)%n",
                WORST_CASE_CLIENT, listNanos, listNanos / 1_000_000.0);

        TransactionRepository mapRepository = new TransactionMapRepository(transactions);
        long mapNanos = measureLookup(mapRepository, WORST_CASE_CLIENT);
        System.out.printf("Map  (mesmo cliente %s): %d ns (%.3f ms)%n",
                WORST_CASE_CLIENT, mapNanos, mapNanos / 1_000_000.0);
        System.out.printf("Map foi %.1fx mais rapido que List%n",
                (double) listNanos / mapNanos);
    }

    private static void printSearch(TransactionRepository repository, String originName) {
        Optional<Transaction> found = repository.findByOriginName(originName);
        System.out.println(found
                .map(Transaction::toString)
                .orElse("Transação não encontrada para o cliente " + originName));
    }

    private static long measureLookup(TransactionRepository repository, String originName) {
        long start = System.nanoTime();
        repository.findByOriginName(originName);
        return System.nanoTime() - start;
    }
}
