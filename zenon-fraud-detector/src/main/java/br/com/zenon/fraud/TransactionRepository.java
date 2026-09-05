package br.com.zenon.fraud;

import java.util.Optional;

public interface TransactionRepository {

    Optional<Transaction> findByOriginName(String originName);

    void save(Transaction transaction);

    default void saveAll(java.util.List<Transaction> transactions) {
        for (Transaction transaction : transactions) {
            save(transaction);
        }
    }
}
