package br.com.zenon.fraud;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class TransactionReport {

    public ReportSummary generate(String fileName) {
        Path path = resolvePath(fileName);
        ReportAccumulator accumulator = new ReportAccumulator();

        try (Stream<String> lines = Files.lines(path)) {
            lines.skip(1)
                    .filter(line -> !line.isBlank())
                    .forEach(accumulator::accept);
        } catch (IOException e) {
            throw new RuntimeException("Falha ao ler o arquivo: " + path.toAbsolutePath(), e);
        }

        return accumulator.toSummary();
    }

    private Path resolvePath(String fileName) {
        Path path = Path.of(fileName);
        if (Files.isRegularFile(path)) {
            return path;
        }

        Path fromModuleDirectory = Path.of("..", fileName);
        if (Files.isRegularFile(fromModuleDirectory)) {
            return fromModuleDirectory;
        }

        throw new IllegalArgumentException("Arquivo nao encontrado: " + fileName);
    }

    private static final class ReportAccumulator {
        private long totalLines;
        private long totalFrauds;
        private BigDecimal totalAmount = BigDecimal.ZERO;

        void accept(String line) {
            String[] columns = line.split(",", -1);
            totalLines++;
            totalAmount = totalAmount.add(new BigDecimal(columns[2]));
            if ("1".equals(columns[9])) {
                totalFrauds++;
            }
        }

        ReportSummary toSummary() {
            return new ReportSummary(totalLines, totalFrauds, totalAmount);
        }
    }

    public record ReportSummary(long totalLines, long totalFrauds, BigDecimal totalAmount) {
    }
}
