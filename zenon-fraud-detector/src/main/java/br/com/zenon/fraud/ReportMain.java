package br.com.zenon.fraud;

import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class ReportMain {

    private static final String PAYSIM_CSV = "data/PS_20174392719_1491204439457_log.csv";

    public static void main(String[] args) {
        Locale locale = localeFromArgs(args);
        ResourceBundle messages = ResourceBundle.getBundle("report", locale);
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(locale);

        TransactionReport report = new TransactionReport();
        TransactionReport.ReportSummary summary = report.generate(PAYSIM_CSV);

        System.out.println(messages.getString("report.total.lines") + ": " + summary.totalLines());
        System.out.println(messages.getString("report.total.frauds") + ": " + summary.totalFrauds());
        System.out.println(messages.getString("report.total.value") + ": "
                + currencyFormat.format(summary.totalAmount()));
    }

    private static Locale localeFromArgs(String[] args) {
        if (args.length == 0) {
            return Locale.of("pt", "BR");
        }

        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "pt", "pt-br", "pt_br", "portugues", "portuguese" -> Locale.of("pt", "BR");
            case "en", "en-us", "en_us", "english", "ingles" -> Locale.US;
            default -> {
                ResourceBundle fallback = ResourceBundle.getBundle("report", Locale.of("pt", "BR"));
                System.err.println(MessageFormat.format(
                        fallback.getString("report.invalid.language"),
                        args[0]
                ));
                System.err.println(fallback.getString("report.usage"));
                System.exit(1);
                yield Locale.of("pt", "BR");
            }
        };
    }
}
