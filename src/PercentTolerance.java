// Concrete strategy: the invoice may run up to a percent over the quote
public class PercentTolerance implements InvoicePolicy {
    private final int percent;

    public PercentTolerance(int percent) {
        this.percent = percent;
    }

    @Override 
    public boolean needsApproval(long quoteCents, long invoiceCents) {
        return invoiceCents * 100 > quoteCents * (100 + percent);
    }

    @Override 
    public String describe() {
        return "up to " + percent + "% over the quote is allowed";
    }
}
