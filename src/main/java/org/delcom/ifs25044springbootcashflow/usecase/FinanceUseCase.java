package org.delcom.ifs25044springbootcashflow.usecase;

import org.delcom.ifs25044springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25044springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25044springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25044springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25044springbootcashflow.domain.repository.ITransactionRepository;
import java.util.List;
import java.util.Locale;

/** Proses bisnis cashflow. Tidak ada komponen Vaadin / System.out di sini. */
public class FinanceUseCase {

    private final ITransactionRepository repository;

    public FinanceUseCase(ITransactionRepository repository) {
        this.repository = repository;
    }

    /** Versi untuk input form: jumlah masih berupa teks. */
    public Transaction addTransaction(int userId, String description, String amountText,
                                      TransactionType type, String proofPath) throws ValidationException {
        return addTransaction(userId, description, parseAmount(amountText), type, proofPath);
    }

    public Transaction addTransaction(int userId, String description, long amount,
                                      TransactionType type, String proofPath) throws ValidationException {
        if (description == null || description.isBlank()) {
            throw new ValidationException("Keterangan wajib diisi");
        }
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih besar dari 0");
        }
        if (type == null) {
            throw new ValidationException("Tipe transaksi wajib dipilih");
        }
        return repository.save(userId, description.trim(), amount, type, proofPath);
    }

    public Transaction getTransaction(Integer id) throws ValidationException, EntityNotFoundException {
        requireValidId(id);
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Transaksi", id));
    }

    /** Ambil transaksi hanya jika milik userId (kalau bukan, dianggap tidak ditemukan). */
    public Transaction getOwnedTransaction(int userId, Integer id)
            throws ValidationException, EntityNotFoundException {
        Transaction tx = getTransaction(id);
        if (tx.getUserId() != userId) {
            throw new EntityNotFoundException("Transaksi", id);
        }
        return tx;
    }

    public void deleteTransaction(int userId, Integer id) throws ValidationException, EntityNotFoundException {
        Transaction tx = getOwnedTransaction(userId, id);
        repository.deleteById(tx.getId());
    }

    public List<Transaction> listTransactions(int userId) {
        return listTransactions(userId, null, null, null);
    }

    /** Parameter boleh null: keyword kosong, filter ALL, urutan terbaru. */
    public List<Transaction> listTransactions(int userId, String keyword,
                                              TransactionTypeFilter filter, SortOption sort) {
        String key = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        TransactionTypeFilter f = filter == null ? TransactionTypeFilter.ALL : filter;
        SortOption s = sort == null ? SortOption.NEWEST_FIRST : sort;
        return repository.findByUserId(userId).stream()
                .filter(f::matches)
                .filter(t -> t.getDescription().toLowerCase(Locale.ROOT).contains(key))
                .sorted(s.comparator())
                .toList();
    }

    public FinanceSummary getSummary(int userId) {
        List<Transaction> all = repository.findByUserId(userId);
        long income = all.stream().filter(t -> t.getType() == TransactionType.INCOME)
                .mapToLong(Transaction::getAmount).sum();
        long expense = all.stream().filter(t -> t.getType() == TransactionType.EXPENSE)
                .mapToLong(Transaction::getAmount).sum();
        return new FinanceSummary(all.size(), income, expense);
    }

    /** Saldo = total pemasukan - total pengeluaran. */
    public long getBalance(int userId) {
        return getSummary(userId).balance();
    }

    static long parseAmount(String text) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Jumlah wajib diisi");
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Jumlah harus berupa angka bulat (tanpa titik/koma)");
        }
    }

    private static void requireValidId(Integer id) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID tidak valid");
        }
    }
}
