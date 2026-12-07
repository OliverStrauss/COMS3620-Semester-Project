public class DepositProcessor extends TransactionProcessor {

    @Override
    protected boolean updateBank(double amount) {
        Bank.deposit(amount);
        return true;
    }

    @Override
    protected FinanceDepartment.TransactionType getTransactionType() {
        return FinanceDepartment.TransactionType.DEPOSIT;
    }
}
