import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Adds a VIP meet-and-greet package to a Floor seat.
 */
public class VipPackage extends PriceDecorator {
    public static final long PRICE = 100;

    public VipPackage(TicketPrice wrapped) {
        super(wrapped);
    }

    @Override
    public long cost() {
        return wrapped.cost() + PRICE;
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add("VIP meet-and-greet: +$" + PRICE);
        return lines;
    }
}
