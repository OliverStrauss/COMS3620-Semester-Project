public class HistoricalProcessor extends TransactionProcessor {
    private final FinanceDepartment.TransactionType type;

    public HistoricalProcessor(FinanceDepartment.TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("Transaction type cannot be null.");
        }
        this.type = type;
    }

    @Override
    protected boolean updateBank(double amount) {
        return true; // Historical entries do not modify the live Bank balance
    }

    @Override
    protected FinanceDepartment.TransactionType getTransactionType() {
        return type;
    }
}
