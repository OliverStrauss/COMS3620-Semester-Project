import java.time.LocalDate;
import java.util.List;

public interface FinanceFacade {
    static FinanceFacade getInstance() {
        return FinanceManager.getInstance();
    }
    Receipt processDeposit(String description, double amount);
    Receipt processWithdrawal(String description, double amount);
    Receipt logHistoricalTransaction(String description, double amount, Receipt.TransactionType type, LocalDate date);
    double getCurrentBalance();
    List<Receipt> getAllReceipts();
    Receipt getReceiptById(int id);
}