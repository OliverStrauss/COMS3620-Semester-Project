import java.time.LocalDate;

public abstract class TransactionProcessor {

    /**
     * Template Method: defines the fixed 4-step workflow for processing
     * any financial transaction while delegating bank updates to subclasses.
     */
    public final FinanceDepartment.Receipt execute(String description, double amount, LocalDate date) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Transaction date cannot be null.");
        }

        if (!updateBank(amount)) {
            return null;
        }

        return FinanceDepartment.getInstance().recordReceipt(
                description,
                amount,
                getTransactionType(),
                date
        );
    }

    protected abstract boolean updateBank(double amount);

    protected abstract FinanceDepartment.TransactionType getTransactionType();
}
