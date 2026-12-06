// Strategy: a rule for when a venue's final invoice needs finance approval
public interface InvoicePolicy {
    boolean needsApproval(long quoteCents, long invoiceCents);

    String describe();
}