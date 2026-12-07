import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Adds a flat charge for events on a Saturday or Sunday.
 */
public class WeekendSurcharge extends PriceDecorator {
    public static final long CHARGE = 10;

    public WeekendSurcharge(TicketPrice wrapped) {
        super(wrapped);
    }

    @Override
    public long cost() {
        return wrapped.cost() + CHARGE;
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add("Weekend surcharge: +$" + CHARGE);
        return lines;
    }
}
