import java.util.ArrayList;
import java.util.List;

/**
 * Decorator pattern: the Concrete Component.
 * The section's price for this event: the event's custom price from Set Event Price, or the default.
 */
public class BasePrice implements TicketPrice {
    private final Event event;
    private final Ticket.Section section;

    public BasePrice(Event event, Ticket.Section section) {
        this.event = event;
        this.section = section;
    }

    @Override
    public long cost() {
        return Ticket.priceFor(event, section);
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = new ArrayList<>();
        lines.add(section + " seat: $" + cost());
        return lines;
    }
}
