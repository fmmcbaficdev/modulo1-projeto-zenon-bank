package br.com.zenon.fraud;

import java.math.RoundingMode;

public class ReportMain {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";

    public static void main(String[] args) {
        TransactionReport report = new TransactionReport();
        TransactionReport.ReportSummary summary = report.generate(PAYSIM_CSV);

        System.out.println("Total de linhas: " + summary.totalLines());
        System.out.println("Total de fraudes: " + summary.totalFrauds());
        System.out.println("Valor total transacionado: "
                + summary.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
    }
}
