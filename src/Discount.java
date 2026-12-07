import java.util.List;

/**
 * Decorator pattern: a Concrete Decorator.
 * Takes a percent off everything it wraps. The clerk picks the type at the sale.
 */
public class Discount extends PriceDecorator {

    public enum Type {
        NONE(0), STUDENT(15), MILITARY(20), FAN_CLUB(10);

        private final int percent;

        Type(int percent) {
            this.percent = percent;
        }

        public int getPercent() {
            return percent;
        }

        @Override
        public String toString() {
            return this == NONE ? "No discount" : name() + " (" + percent + "% off)";
        }
    }

    private final Type type;

    public Discount(TicketPrice wrapped, Type type) {
        super(wrapped);
        this.type = type;
    }

    private long amountOff() {
        return percentOf(wrapped.cost(), type.getPercent());
    }

    @Override
    public long cost() {
        return wrapped.cost() - amountOff();
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = wrapped.breakdown();
        lines.add(type.name() + " discount (" + type.getPercent() + "%): -$" + amountOff());
        return lines;
    }
}
