import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Chain of Responsibility: the concrete handlers for Schedule Live Broadcast.
// Each nested class checks one rule about a ScheduleRequest and throws
// IllegalArgumentException if it fails. BroadcastSchedule links them into a chain
public class ScheduleChecks {

    // 3.0 only events Live Events has scheduled (not drafts or pending finance approval)
    static class EventScheduled extends BroadcastCheck<ScheduleRequest> {
        @Override
        protected void checkRule(ScheduleRequest request) {
            Event event = request.getEvent();
            if (event.getStatus() != Event.Status.SCHEDULED) {
                throw new IllegalArgumentException(event.getName() + " is " + event.getStatus()
                        + ", so it can't be broadcast until it's scheduled.");
            }
        }
    }

    // 3.1 isUpcoming: the event's date can't have passed
    static class EventUpcoming extends BroadcastCheck<ScheduleRequest> {
        @Override
        protected void checkRule(ScheduleRequest request) {
            Event event = request.getEvent();
            if (!event.isUpcoming()) {
                throw new IllegalArgumentException(event.getName() + " is on " + event.getDate()
                        + ", which has already passed.");
            }
        }
    }

    // New rule: networks sell shows in fixed time slots, so a broadcast has to start within
    // 2 hours of the show's regular start time, both ends included
    // (Raw at 20:00 allows 18:00 through 22:00). Times are compared on the same day
    static class StartTimeInSlot extends BroadcastCheck<ScheduleRequest> {
        private static final int SLOT_MINUTES = 120;
        private static final int LAST_MINUTE_OF_DAY = 23 * 60 + 59;
        private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

        @Override
        protected void checkRule(ScheduleRequest request) {
            Show show = request.getShow();
            int regular = minuteOfDay(show.getStartTime());
            // Kept inside the same day, so a window never wraps past midnight
            int earliest = Math.max(0, regular - SLOT_MINUTES);
            int latest = Math.min(LAST_MINUTE_OF_DAY, regular + SLOT_MINUTES);

            int start = minuteOfDay(request.getStartTime());
            if (start < earliest || start > latest) {
                throw new IllegalArgumentException(show.getName() + " normally airs at "
                        + format(regular) + ", so a broadcast must start between "
                        + format(earliest) + " and " + format(latest) + ".");
            }
        }

        private static int minuteOfDay(LocalTime time) {
            return time.getHour() * 60 + time.getMinute();
        }

        private static String format(int minuteOfDay) {
            return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60).format(TIME_FORMAT);
        }
    }

    // 3.2 hasBroadcastFor: an event gets at most one (non-cancelled) broadcast.
    // Asks the BroadcastSchedule, since it holds every broadcast
    static class NoExistingBroadcast extends BroadcastCheck<ScheduleRequest> {
        private final BroadcastSchedule schedule;

        NoExistingBroadcast(BroadcastSchedule schedule) {
            this.schedule = schedule;
        }

        @Override
        protected void checkRule(ScheduleRequest request) {
            Event event = request.getEvent();
            LiveBroadcast existing = schedule.hasBroadcastFor(event);
            if (existing != null) {
                throw new IllegalArgumentException(event.getName() + " already has a live broadcast: " + existing);
            }
        }
    }

    // 3.3 getNetwork: the show's network has to be in Networks.txt
    static class NetworkExists extends BroadcastCheck<ScheduleRequest> {
        @Override
        protected void checkRule(ScheduleRequest request) {
            Show show = request.getShow();
            if (show.getNetwork() == null) {
                throw new IllegalArgumentException(show.getName() + " has no network (ID "
                        + show.getNetworkId() + " not found).");
            }
        }
    }

    // 3.4 isSlotTaken: the network can't already be airing something at that time.
    // Asks the BroadcastSchedule, since it holds every broadcast.
    // Runs after NetworkExists, so the network is never null here
    static class TimeSlotFree extends BroadcastCheck<ScheduleRequest> {
        private final BroadcastSchedule schedule;

        TimeSlotFree(BroadcastSchedule schedule) {
            this.schedule = schedule;
        }

        @Override
        protected void checkRule(ScheduleRequest request) {
            Show show = request.getShow();
            Event event = request.getEvent();
            Network network = show.getNetwork();
            LiveBroadcast clash = schedule.isSlotTaken(network, event.getDate(),
                    request.getStartTime(), show.getLengthMinutes());
            if (clash != null) {
                throw new IllegalArgumentException(network.getName() + " already has a broadcast at that time: " + clash);
            }
        }
    }
}
