// Concrete strategy: the invoice may run up to a fixed amount over the quote
public class FlatTolerance implements InvoicePolicy {
    private final long allowanceCents;

    public FlatTolerance(long allowanceCents) {
        this.allowanceCents = allowanceCents;
    }

    @Override 
    public boolean needsApproval(long quoteCents, long invoiceCents) {
        return invoiceCents > quoteCents + allowanceCents;
    }
    
    @Override 
    public String describe() {
        return "up to " + Venue.dollars(allowanceCents) + " over the quote is allowed";
    }
}
