import java.util.List;

/**
 * Decorator pattern: the Component.
 * Anything that can say what a ticket costs and why.
 * BasePrice is the plain price. Each PriceDecorator wraps another TicketPrice
 * and changes its cost, so pricing rules stack at run time.
 */
public interface TicketPrice {
    // Total cost in dollars
    long cost();

    // One line per pricing step, like "Service fee: +$8"
    List<String> breakdown();
}
