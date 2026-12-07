import java.util.List;

/**
 * Decorator pattern: the Base Decorator.
 * Wraps another TicketPrice and passes calls through to it.
 * Subclasses change the cost and add their own line to the breakdown.
 */
public abstract class PriceDecorator implements TicketPrice {
    protected final TicketPrice wrapped;

    protected PriceDecorator(TicketPrice wrapped) {
        if (wrapped == null) {
            throw new IllegalArgumentException("A decorator needs a price to wrap");
        }
        this.wrapped = wrapped;
    }

    @Override
    public long cost() {
        return wrapped.cost();
    }

    @Override
    public List<String> breakdown() {
        return wrapped.breakdown();
    }

    // Percent of an amount, rounded to the nearest dollar
    protected static long percentOf(long amount, int percent) {
        return Math.round(amount * percent / 100.0);
    }
}
