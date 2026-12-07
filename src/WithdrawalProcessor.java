public class WithdrawalProcessor extends TransactionProcessor {

    @Override
    protected boolean updateBank(double amount) {
        return Bank.withdraw(amount);
    }

    @Override
    protected FinanceDepartment.TransactionType getTransactionType() {
        return FinanceDepartment.TransactionType.WITHDRAWAL;
    }
}
