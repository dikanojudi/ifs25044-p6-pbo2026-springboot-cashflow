package org.delcom.ifs25044springbootcashflow.domain.repository;

import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.exception.DomainException;
import java.util.List;

/** Port layanan AI: mengubah teks bebas menjadi daftar transaksi. */
public interface IFinanceAiService {
    List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException;
}
