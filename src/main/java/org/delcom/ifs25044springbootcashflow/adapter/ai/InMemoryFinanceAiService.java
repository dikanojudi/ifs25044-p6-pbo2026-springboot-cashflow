package org.delcom.ifs25044springbootcashflow.adapter.ai;

import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.repository.IFinanceAiService;
import java.util.List;

/** Stub AI deterministik untuk unit test (tanpa jaringan). */
public class InMemoryFinanceAiService implements IFinanceAiService {

    private final List<AiGeneratedTransaction> fixed;

    public InMemoryFinanceAiService() {
        this(List.of(
                new AiGeneratedTransaction("Gaji bulanan", 5_000_000, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan siang", 25_000, TransactionType.EXPENSE)));
    }

    public InMemoryFinanceAiService(List<AiGeneratedTransaction> fixed) {
        this.fixed = fixed;
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) {
        return fixed;
    }
}
