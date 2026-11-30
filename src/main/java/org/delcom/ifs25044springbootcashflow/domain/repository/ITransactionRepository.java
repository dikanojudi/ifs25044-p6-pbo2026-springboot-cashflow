package org.delcom.ifs25044springbootcashflow.domain.repository;

import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import java.util.List;

public interface ITransactionRepository extends IRepository<Transaction, Integer> {
    /** Membuat transaksi baru (createdAt = sekarang) lalu menyimpannya. */
    Transaction save(int userId, String description, long amount, TransactionType type, String proofPath);

    /** Transaksi milik user, terbaru di atas. */
    List<Transaction> findByUserId(int userId);
}
