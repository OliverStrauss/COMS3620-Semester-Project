public class StrictPolicy implements InvoicePolicy {
    @Override
    public boolean needsApproval(long quoteCents, long invoiceCents) {
        return invoiceCents > quoteCents;
    }

    @Override 
    public String describe() {
        return "any amount over the quote needs finance approval";
    }
}
