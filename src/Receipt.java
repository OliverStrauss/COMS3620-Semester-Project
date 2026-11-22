import java.time.LocalDate;

public class Receipt{
        private int transactionId;
        private String transactionDescription;
        private LocalDate dateOfTransaction;
        private double amount;
        private TransactionType transactionType;
        public enum TransactionType{
            DEPOSIT,
            WITHDRAWAL
        }

        public Receipt(int transactionId, String transactionDescription, double amount, TransactionType transactionType, LocalDate dateOfTransaction){
            this.transactionId = transactionId;
            this.transactionDescription = transactionDescription;
            this.amount = amount;
            this.transactionType = transactionType;
            this.dateOfTransaction = dateOfTransaction;
        }

        // Constructor for new transactions with a custom date
        public Receipt(String transactionDescription, double amount, TransactionType transactionType, LocalDate dateOfTransaction) {
            this(IdGenerator.nextId("Data/TransactionLog.txt"), transactionDescription, amount, transactionType, dateOfTransaction);
        }

        // Constructor for new transactions happening today
        public Receipt(String transactionDescription, double amount, TransactionType transactionType) {
            this(IdGenerator.nextId("Data/TransactionLog.txt"), transactionDescription, amount, transactionType, LocalDate.now());
        }

        public int getTransactionId() { return this.transactionId; }
        public String getTransactionDescription() { return this.transactionDescription; }
        public LocalDate getDateOfTransaction() { return this.dateOfTransaction; }
        public double getTransactionAmount() { return this.amount; }
        public TransactionType getTransactionType() { return this.transactionType; }
        
        @Override
        public String toString() {
            return String.format("#%d | %-10s | $%,10.2f | %s | %s",
                    transactionId, transactionType, amount, dateOfTransaction, transactionDescription);
        }
    }
