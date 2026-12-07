import java.time.LocalTime;

// Chain of Responsibility: the request. Everything the scheduling checks need to know
// about a broadcast someone wants to schedule, passed down the chain as one object
public class ScheduleRequest {
    private final Show show;
    private final Event event;
    private final LocalTime startTime;

    public ScheduleRequest(Show show, Event event, LocalTime startTime) {
        this.show = show;
        this.event = event;
        this.startTime = startTime;
    }

    public Show getShow() {
        return show;
    }

    public Event getEvent() {
        return event;
    }

    public LocalTime getStartTime() {
        return startTime;
    }
}
