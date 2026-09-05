package br.com.zenon.fraud;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository {

    private static final String JDBC_URL =
            "jdbc:mysql://localhost:3306/zenon?allowPublicKeyRetrieval=true&useSSL=false";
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
