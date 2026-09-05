package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class EfficientTransactionIngestor {

    public static final int BATCH_SIZE = 10_000;
    public static final int STREAM_LIMIT = 10_000;

    private final int threadCount;
    private final boolean virtualThreads;

    public EfficientTransactionIngestor() {
        this(Math.max(4, Runtime.getRuntime().availableProcessors()), false);
    }

    public EfficientTransactionIngestor(int threadCount, boolean virtualThreads) {
        this.threadCount = threadCount;
        this.virtualThreads = virtualThreads;
    }

    public void readAsStream(String fileName, Consumer<Transaction> consumer) {
        readAsStream(fileName, consumer, STREAM_LIMIT);
    }

    public void readAsStream(String fileName, Consumer<Transaction> consumer, int limit) {
        File file = resolveFile(fileName);
        int accepted = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null && accepted < limit) {
                if (line.isBlank()) {
                    continue;
                }
                Optional<Transaction> transaction = parseLine(line);
                if (transaction.isPresent()) {
                    consumer.accept(transaction.get());
                    accepted++;
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Falha ao ler o arquivo: " + file.getAbsolutePath(), e);
        }
    }

    public void readBatch(String fileName, Consumer<List<Transaction>> consumer) {
        File file = resolveFile(fileName);
        ExecutorService executor = virtualThreads
                ? Executors.newVirtualThreadPerTaskExecutor()
                : Executors.newFixedThreadPool(threadCount);
        List<Future<?>> tasks = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine();
            List<Transaction> batch = new ArrayList<>(BATCH_SIZE);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                parseLine(line).ifPresent(batch::add);
                if (batch.size() == BATCH_SIZE) {
                    tasks.add(submit(executor, consumer, batch));
                    batch = new ArrayList<>(BATCH_SIZE);
                }
            }
            if (!batch.isEmpty()) {
                tasks.add(submit(executor, consumer, batch));
            }
            await(tasks);
        } catch (IOException e) {
            throw new RuntimeException("Falha ao ler o arquivo: " + file.getAbsolutePath(), e);
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.MINUTES)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                executor.shutdownNow();
            }
        }
    }

    private Future<?> submit(
            ExecutorService executor,
            Consumer<List<Transaction>> consumer,
            List<Transaction> batch
    ) {
        List<Transaction> snapshot = List.copyOf(batch);
        return executor.submit(() -> consumer.accept(snapshot));
    }

    private void await(List<Future<?>> tasks) {
        for (Future<?> task : tasks) {
            try {
                task.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Ingestao interrompida", e);
            } catch (ExecutionException e) {
                throw new RuntimeException("Falha ao processar lote", e.getCause());
            }
        }
    }

    private File resolveFile(String fileName) {
        File file = new File(fileName);
        if (file.isFile()) {
            return file;
        }
        File fromModuleDirectory = new File("..", fileName);
        if (fromModuleDirectory.isFile()) {
            return fromModuleDirectory;
        }
        throw new IllegalArgumentException("Arquivo nao encontrado: " + fileName);
    }

    private Optional<Transaction> parseLine(String line) {
        try {
            String[] columns = line.split(",", -1);
            return Optional.of(new Transaction(
                    Integer.parseInt(columns[0]),
                    TransactionType.valueOf(columns[1]),
                    new BigDecimal(columns[2]),
                    new TransactionCustomer(columns[3], new BigDecimal(columns[4]), new BigDecimal(columns[5])),
                    new TransactionCustomer(columns[6], new BigDecimal(columns[7]), new BigDecimal(columns[8])),
                    "1".equals(columns[9]),
                    "1".equals(columns[10])
            ));
        } catch (RuntimeException e) {
            System.err.println("Erro: " + line + " | " + e);
            return Optional.empty();
        }
    }
}
