import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FinanceManager implements FinanceFacade {
    private static final FinanceManager INSTANCE = new FinanceManager();
    private Map<Integer, Receipt> transactionLog = null;
    private static final String CSV_FILE_PATH = "Data/TransactionLog.txt";

    private FinanceManager() {}

    public static FinanceManager getInstance() {
        return INSTANCE;
    }

        //--- Storage Methods ---
    @Override
     /**
     * Calls the Bank API to deposit funds, then logs and saves a Receipt.
     */
    public Receipt processDeposit(String description, double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive.");
        }

        Bank.deposit(amount);

        return createAndSaveReceipt(description, amount, Receipt.TransactionType.DEPOSIT);
    }

    @Override
    /**
     * Calls the Bank API to withdraw funds, then logs and saves a Receipt.
     */
    public Receipt processWithdrawal(String description, double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }

        if (!Bank.withdraw(amount)) {
            return null; // Prevents logging a receipt when funds are insufficient
        }

        return createAndSaveReceipt(description, amount, Receipt.TransactionType.WITHDRAWAL);
    }

    @Override
    /**
     * Logs a transaction that has already occurred in the Bank.
     * Saves a Receipt to the CSV without altering the current Bank balance.
     */
    public Receipt logHistoricalTransaction(String description, double amount, Receipt.TransactionType type, LocalDate date) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Transaction date cannot be null.");
        }

        ensureLogIsLoaded();
        Receipt receipt = new Receipt(description, amount, type, date);
        transactionLog.put(receipt.getTransactionId(), receipt);
        saveLogToCSV();
        return receipt;
    }

    @Override
    /**
     * Queries the Bank API for the current balance.
     */
    public double getCurrentBalance() {
        return Bank.getBalance();
    }
    
    private Receipt createAndSaveReceipt(String description, double amount, Receipt.TransactionType type) {
        ensureLogIsLoaded();
        Receipt receipt = new Receipt(description, amount, type);
        transactionLog.put(receipt.getTransactionId(), receipt);
        saveLogToCSV();
        return receipt;
    }

    @Override
    public List<Receipt> getAllReceipts() {
        ensureLogIsLoaded();
        return new ArrayList<>(transactionLog.values());
    }

    @Override
    public Receipt getReceiptById(int id) {
        ensureLogIsLoaded();
        return transactionLog.get(id);
    }

    private void ensureLogIsLoaded() {
        if (transactionLog != null) {
            return;
        }

        transactionLog = new HashMap<>();
        File file = new File(CSV_FILE_PATH);
        if (!file.exists()) {
            return;
        }

        ArrayList<ArrayList<Object>> parsedRows = CsvParser.parsecsv(file);

        for (ArrayList<Object> row : parsedRows) {
            if (row.size() < 5)
                continue;

            try {
                int transactionId = Integer.parseInt(row.get(0).toString().trim());
                String transactionDescription = row.get(1).toString().trim();
                LocalDate dateOfTransaction = LocalDate.parse(row.get(2).toString().trim());
                double amount = Double.parseDouble(row.get(3).toString().trim());
                Receipt.TransactionType transactionType = Receipt.TransactionType.valueOf(row.get(4).toString().trim().toUpperCase());

                Receipt receipt = new Receipt(transactionId, transactionDescription, amount, transactionType,
                        dateOfTransaction);
                transactionLog.put(transactionId, receipt);
            } catch (Exception e) {
                System.err.println("Skipping malformed finance row: " + row + " -> " + e.getMessage());
            }
        }
    }

    private void saveLogToCSV() {
        if (transactionLog == null) return;

        List<List<Object>> rowsToWrite = new ArrayList<>();
        for (Receipt receipt : transactionLog.values()) {
            List<Object> row = new ArrayList<>();
            row.add(receipt.getTransactionId());
            row.add(receipt.getTransactionDescription());
            row.add(receipt.getDateOfTransaction().toString());
            row.add(receipt.getTransactionAmount());
            row.add(receipt.getTransactionType().name());
            rowsToWrite.add(row);
        }

        try {
            CsvWriter.writeAll(CSV_FILE_PATH, rowsToWrite);
        } catch (IOException e) {
            System.err.println("Error writing to TransactionLog CSV: " + e.getMessage());
        }
    }
}
