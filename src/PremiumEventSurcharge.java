import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Premium live events, like Survivor Series, cost 20% more.
 */
public class PremiumEventSurcharge extends PriceDecorator {
    public static final int PERCENT = 20;

    public PremiumEventSurcharge(TicketPrice wrapped) {
        super(wrapped);
    }

    private long surcharge() {
        return percentOf(wrapped.cost(), PERCENT);
    }

    @Override
    public long cost() {
        return wrapped.cost() + surcharge();
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add("Premium event surcharge (" + PERCENT + "%): +$" + surcharge());
        return lines;
    }
}
