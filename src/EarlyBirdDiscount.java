import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Takes 10% off when the ticket is bought at least 30 days before the event.
 */
public class EarlyBirdDiscount extends PriceDecorator {
    public static final int PERCENT = 10;
    public static final int DAYS_AHEAD = 30;

    public EarlyBirdDiscount(TicketPrice wrapped) {
        super(wrapped);
    }

    private long amountOff() {
        return percentOf(wrapped.cost(), PERCENT);
    }

    @Override
    public long cost() {
        return wrapped.cost() - amountOff();
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add("Early bird discount (" + PERCENT + "%, " + DAYS_AHEAD + "+ days ahead): -$" + amountOff());
        return lines;
    }
}
