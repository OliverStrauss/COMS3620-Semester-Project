// Chain of Responsibility: the handler. Each subclass checks one rule about a request
// (T is what's being checked, like a ScheduleRequest or a LiveBroadcast).
// If the rule passes, the request goes on to the next check in the chain;
// if it fails, the check throws IllegalArgumentException and the chain stops there
public abstract class BroadcastCheck<T> {
    private BroadcastCheck<T> next;

    // Links the check that runs after this one. Returns next so links can be chained,
    // like a.setNext(b).setNext(c)
    public BroadcastCheck<T> setNext(BroadcastCheck<T> next) {
        this.next = next;
        return next;
    }

    // Runs this check's rule, then passes the request down the chain
    public void check(T request) {
        checkRule(request);
        if (next != null) {
            next.check(request);
        }
    }

    // This check's one rule. Throws IllegalArgumentException with a readable message if it fails
    protected abstract void checkRule(T request);
}
