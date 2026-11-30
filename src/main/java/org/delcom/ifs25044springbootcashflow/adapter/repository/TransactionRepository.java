package org.delcom.ifs25044springbootcashflow.adapter.repository;

import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.repository.ITransactionRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Implementasi in-memory ITransactionRepository (untuk unit test). */
public class TransactionRepository extends InMemoryRepository<Transaction> implements ITransactionRepository {

    @Override
    protected void assignId(Transaction entity, int id) {
        entity.setId(id);
    }

    @Override
    public Transaction save(int userId, String description, long amount, TransactionType type, String proofPath) {
        return add(new Transaction(null, userId, description, amount, type, proofPath, LocalDateTime.now()));
    }

    @Override
    public List<Transaction> findByUserId(int userId) {
        return findBy(t -> t.getUserId() == userId).stream()
                .sorted(Comparator.comparing(Transaction::getCreatedAt)
                        .thenComparing(Transaction::getId).reversed())
                .toList();
    }
}
