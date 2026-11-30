package org.delcom.ifs25044springbootcashflow.adapter.repository;

import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.repository.ITransactionRepository;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;

/** Implementasi JDBC (PostgreSQL saat runtime, H2 saat tes). */
public class JdbcTransactionRepository implements ITransactionRepository {

    private static final String SELECT = "SELECT id, user_id, description, amount, type, proof_path, created_at FROM transactions";
    private static final String ORDER = " ORDER BY created_at DESC, id DESC";

    private static final RowMapper<Transaction> MAPPER = (rs, rowNum) -> new Transaction(
            rs.getInt("id"),
            rs.getInt("user_id"),
            rs.getString("description"),
            rs.getLong("amount"),
            TransactionType.valueOf(rs.getString("type")),
            rs.getString("proof_path"),
            rs.getTimestamp("created_at").toLocalDateTime());

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    public JdbcTransactionRepository(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.insert = new SimpleJdbcInsert(dataSource)
                .withTableName("transactions")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    public Transaction add(Transaction t) {
        Map<String, Object> values = new HashMap<>();
        values.put("user_id", t.getUserId());
        values.put("description", t.getDescription());
        values.put("amount", t.getAmount());
        values.put("type", t.getType().name());
        values.put("proof_path", t.getProofPath());
        values.put("created_at", Timestamp.valueOf(t.getCreatedAt()));
        t.setId(insert.executeAndReturnKey(values).intValue());
        return t;
    }

    @Override
    public Transaction save(int userId, String description, long amount, TransactionType type, String proofPath) {
        return add(new Transaction(null, userId, description, amount, type, proofPath, LocalDateTime.now()));
    }

    @Override
    public Optional<Transaction> findById(Integer id) {
        return jdbc.query(SELECT + " WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<Transaction> findAll() {
        return jdbc.query(SELECT + ORDER, MAPPER);
    }

    @Override
    public List<Transaction> findByUserId(int userId) {
        return jdbc.query(SELECT + " WHERE user_id = ?" + ORDER, MAPPER, userId);
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM transactions WHERE id = ?", id) > 0;
    }
}
