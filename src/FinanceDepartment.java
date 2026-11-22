import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class FinanceDepartment extends Department {
    private static final FinanceDepartment INSTANCE = new FinanceDepartment();
    private final FinanceFacade finance = FinanceFacade.getInstance();

    private FinanceDepartment() {
        super("Finance Department");
    }

    public static FinanceDepartment getInstance() {
        return INSTANCE;
    }

    @Override
    protected List<String> getUseCases() {
        return List.of(
            "Deposit Funds",
            "Withdraw Funds",
            "View All Transactions",
            "View Transaction by ID",
            "Log Past Transaction"
        );
    }

    @Override
    protected void runUseCase(int choice, Scanner in) {
        switch (choice) {
            case 0 -> uiDeposit(in);
            case 1 -> uiWithdraw(in);
            case 2 -> uiViewAllTransactions();
            case 3 -> uiViewTransactionById(in);
            case 4 -> uiLogPastTransaction(in);
            default -> System.out.println("Invalid choice.");
        }
    }

    // --- Text UI Execution Flows ---

    private void uiDeposit(Scanner in) {
        System.out.println("\n=== RECORD DEPOSIT ===");
        System.out.printf("Current Bank Balance: $%,.2f\n", finance.getCurrentBalance());

        String description = askText(in, "Enter deposit description: ", "Ticket & Merch Revenue");
        double amount = askPositiveDouble(in, "Enter deposit amount: $");

        try {
            Receipt receipt = finance.processDeposit(description, amount);
            System.out.println("Successfully deposited funds and logged receipt:");
            System.out.println("   └─ " + receipt);
            System.out.printf("Updated Bank Balance: $%,.2f\n", finance.getCurrentBalance());
        } catch (Exception e) {
            System.out.println("Deposit failed: " + e.getMessage());
        }
    }

    private void uiWithdraw(Scanner in) {
        System.out.println("\n=== RECORD WITHDRAWAL ===");
        System.out.printf("Current Bank Balance: $%,.2f\n", finance.getCurrentBalance());

        String description = askText(in, "Enter withdrawal description: ", "Wrestler Payroll / Operations");
        double amount = askPositiveDouble(in, "Enter withdrawal amount: $");

        try {
            Receipt receipt = finance.processWithdrawal(description, amount);
            if (receipt == null) {
                System.out.println("Withdrawal rejected by Bank (insufficient funds).");
                return;
            }
            System.out.println("Successfully withdrew funds and logged receipt:");
            System.out.println("   └─ " + receipt);
            System.out.printf("Updated Bank Balance: $%,.2f\n", finance.getCurrentBalance());
        } catch (Exception e) {
            System.out.println("Withdrawal failed: " + e.getMessage());
        }
    }

    private void uiViewAllTransactions() {
        List<Receipt> allReceipts = finance.getAllReceipts();

        System.out.println("\n======================================================================");
        System.out.println("                   MASTER PROMOTION TRANSACTION LOG                   ");
        System.out.printf(" Current Bank Balance: $%,.2f\n", finance.getCurrentBalance());
        System.out.println("======================================================================");

        if (allReceipts.isEmpty()) {
            System.out.println(" No financial transactions recorded on disk.");
            System.out.println("======================================================================");
            return;
        }

        // Sort by transaction ID so they print in chronological order
        allReceipts.sort((r1, r2) -> Integer.compare(r1.getTransactionId(), r2.getTransactionId()));

        for (Receipt receipt : allReceipts) {
            System.out.println(" " + receipt);
        }
        System.out.println("======================================================================");
    }

    private void uiViewTransactionById(Scanner in) {
        System.out.println("\n=== TRANSACTION RECEIPT LOOKUP ===");
        int id = Math.toIntExact(askPositiveLong(in, "Enter Transaction ID: ", null));

        Receipt receipt = finance.getReceiptById(id);

        System.out.println("\n=======================================================");
        System.out.printf(" TRANSACTION RECEIPT: ID #%d\n", id);
        System.out.println("=======================================================");

        if (receipt == null) {
            System.out.println(" No transaction found with ID #" + id + ".");
            System.out.println("=======================================================");
            return;
        }

        System.out.printf(" Type:        %s\n", receipt.getTransactionType());
        System.out.printf(" Amount:      $%,.2f\n", receipt.getTransactionAmount());
        System.out.printf(" Date:        %s\n", receipt.getDateOfTransaction());
        System.out.printf(" Description: %s\n", receipt.getTransactionDescription());
        System.out.println("=======================================================");
    }

    private void uiLogPastTransaction(Scanner in) {
        System.out.println("\n=== LOG PAST TRANSACTION (NO BANK UPDATE) ===");
        System.out.println("Note: This records a receipt in the log without changing the live Bank balance.");

        // 1. Choose Transaction Type
        System.out.println("Select transaction type:");
        System.out.println("[0] DEPOSIT");
        System.out.println("[1] WITHDRAWAL");
        int typeChoice = Math.toIntExact(askNonNegativeLong(in, "Enter choice (0 or 1): ", 0L));

        Receipt.TransactionType type;
        if (typeChoice == 0) {
            type = Receipt.TransactionType.DEPOSIT;
        } else if (typeChoice == 1) {
            type = Receipt.TransactionType.WITHDRAWAL;
        } else {
            System.out.println("Invalid transaction type selected.");
            return;
        }

        // 2. Gather details and date
        String description = askText(in, "Enter transaction description: ", "Historical Entry");
        double amount = askPositiveDouble(in, "Enter transaction amount: $");
        LocalDate date = askDate(in, "Transaction date (YYYY-MM-DD, enter for today): ", LocalDate.now());

        // 3. Save receipt only
        try {
            Receipt receipt = finance.logHistoricalTransaction(description, amount, type, date);
            System.out.println("Successfully logged past receipt (Bank balance unchanged):");
            System.out.println("   └─ " + receipt);
        } catch (Exception e) {
            System.out.println("Failed to log transaction: " + e.getMessage());
        }
    }


    // Helper for decimal currency input
    private double askPositiveDouble(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = in.nextLine().trim();
            try {
                double val = Double.parseDouble(input);
                if (val > 0) {
                    return val;
                }
                System.out.println("Please enter an amount greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter a valid dollar amount (e.g., 250.50).");
            }
        }
    }
}