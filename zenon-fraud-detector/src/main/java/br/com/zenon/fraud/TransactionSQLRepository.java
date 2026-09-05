package br.com.zenon.fraud;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository {

    private static final String JDBC_URL =
            "jdbc:mysql://localhost:3306/zenon?allowPublicKeyRetrieval=true&useSSL=false&rewriteBatchedStatements=true&useServerPrepStmts=false";
    private static final String USER = "root";
    private static final String PASSWORD = "senha123";

    private static final String INSERT_SQL = """
            INSERT INTO TRANSACTIONS (
                step, type, amount,
                origin_name, origin_old_balance, origin_new_balance,
                recipient_name, recipient_old_balance, recipient_new_balance,
                is_fraud, is_flagged_fraud
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_ORIGIN_SQL = """
            SELECT step, type, amount,
                   origin_name, origin_old_balance, origin_new_balance,
                   recipient_name, recipient_old_balance, recipient_new_balance,
                   is_fraud, is_flagged_fraud
              FROM TRANSACTIONS
             WHERE origin_name = ?
             LIMIT 1
            """;

    private final Connection connection;
    private final PreparedStatement insertStatement;

    public TransactionSQLRepository() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            this.connection = DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
            this.connection.setAutoCommit(false);
            this.insertStatement = connection.prepareStatement(INSERT_SQL);
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Falha ao conectar no MySQL", e);
        }
    }

    @Override
    public void save(Transaction transaction) {
        try {
            bind(insertStatement, transaction);
            insertStatement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao salvar transacao", e);
        }
    }

    public void commit() {
        try {
            connection.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao confirmar transacao no MySQL", e);
        }
    }

    @Override
    public void saveAll(java.util.List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            return;
        }
        try (Connection batchConnection = openConnection();
             PreparedStatement statement = batchConnection.prepareStatement(INSERT_SQL)) {
            batchConnection.setAutoCommit(false);
            for (Transaction transaction : transactions) {
                bind(statement, transaction);
                statement.addBatch();
            }
            statement.executeBatch();
            batchConnection.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao salvar lote de transacoes", e);
        }
    }

    public void truncate() {
        try (Connection batchConnection = openConnection();
             PreparedStatement statement = batchConnection.prepareStatement("TRUNCATE TABLE TRANSACTIONS")) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao limpar TRANSACTIONS", e);
        }
    }

    public IngestionTotals totals() {
        String sql = "SELECT COUNT(*) AS total, COALESCE(SUM(is_fraud), 0) AS frauds, COALESCE(SUM(amount), 0) AS amount FROM TRANSACTIONS";
        try (Connection batchConnection = openConnection();
             PreparedStatement statement = batchConnection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return new IngestionTotals(
                    resultSet.getLong("total"),
                    resultSet.getLong("frauds"),
                    resultSet.getBigDecimal("amount")
            );
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao consultar totais", e);
        }
    }

    public static Connection openConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL nao encontrado", e);
        }
        return DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
    }

    @Override
    public Optional<Transaction> findByOriginName(String originName) {
        try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ORIGIN_SQL)) {
            statement.setString(1, originName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRow(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Falha ao buscar transacao de origem " + originName, e);
        }
    }

    private void bind(PreparedStatement statement, Transaction transaction) throws SQLException {
        statement.setInt(1, transaction.step());
        statement.setString(2, transaction.type().name());
        statement.setBigDecimal(3, transaction.amount());
        statement.setString(4, transaction.origin().name());
        statement.setBigDecimal(5, transaction.origin().oldBalance());
        statement.setBigDecimal(6, transaction.origin().newBalance());
        statement.setString(7, transaction.recipient().name());
        statement.setBigDecimal(8, transaction.recipient().oldBalance());
        statement.setBigDecimal(9, transaction.recipient().newBalance());
        statement.setBoolean(10, transaction.isFraud());
        statement.setBoolean(11, transaction.isFlaggedFraud());
    }

    private Transaction mapRow(ResultSet resultSet) throws SQLException {
        return new Transaction(
                resultSet.getInt("step"),
                TransactionType.valueOf(resultSet.getString("type")),
                resultSet.getBigDecimal("amount"),
                new TransactionCustomer(
                        resultSet.getString("origin_name"),
                        resultSet.getBigDecimal("origin_old_balance"),
                        resultSet.getBigDecimal("origin_new_balance")
                ),
                new TransactionCustomer(
                        resultSet.getString("recipient_name"),
                        resultSet.getBigDecimal("recipient_old_balance"),
                        resultSet.getBigDecimal("recipient_new_balance")
                ),
                resultSet.getBoolean("is_fraud"),
                resultSet.getBoolean("is_flagged_fraud")
        );
    }
}
