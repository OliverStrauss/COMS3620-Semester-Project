import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Adds a flat processing fee to every ticket. It goes on last, so discounts never reduce it.
 */
public class ServiceFee extends PriceDecorator {
    public static final long FEE = 8;

    public ServiceFee(TicketPrice wrapped) {
        super(wrapped);
    }

    @Override
    public long cost() {
        return wrapped.cost() + FEE;
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add("Service fee: +$" + FEE);
        return lines;
    }
}
