// Chain of Responsibility: the concrete handlers for Record Broadcast Ratings and
// Cancel Live Broadcast. Each nested class checks one rule about a LiveBroadcast and throws
// IllegalArgumentException if it fails. BroadcastSchedule links them into chains
public class LiveBroadcastChecks {

    // ---- Record Broadcast Ratings ----

    // 4.1 a cancelled broadcast never aired, so it has no ratings
    static class NotCancelledForRatings extends BroadcastCheck<LiveBroadcast> {
        @Override
        protected void checkRule(LiveBroadcast b) {
            if (b.getStatus() == LiveBroadcast.BroadcastStatus.CANCELLED) {
                throw new IllegalArgumentException("Broadcast #" + b.getId() + " was cancelled, so it has no ratings.");
            }
        }
    }

    // 4.2 ratings are only recorded once per broadcast
    static class NoRatingsYet extends BroadcastCheck<LiveBroadcast> {
        @Override
        protected void checkRule(LiveBroadcast b) {
            if (b.getViewers() != null || b.getStatus() == LiveBroadcast.BroadcastStatus.AIRED) {
                String count = b.getViewers() == null ? "unknown" : String.format("%,d", b.getViewers());
                throw new IllegalArgumentException("Broadcast #" + b.getId() + " already has ratings: "
                        + count + " viewers.");
            }
        }
    }

    // 4.3 hasFinishedAiring: ratings only come in after the show's full length has gone by
    static class FinishedAiring extends BroadcastCheck<LiveBroadcast> {
        @Override
        protected void checkRule(LiveBroadcast b) {
            Show show = Show.findById(b.getShowId());
            int length = show == null ? 0 : show.getLengthMinutes();
            if (!b.hasFinishedAiring(length)) {
                throw new IllegalArgumentException("Broadcast #" + b.getId() + " hasn't finished airing yet (airs "
                        + b.getAirDate() + " at " + b.getStartTime() + ").");
            }
        }
    }

    // ---- Cancel Live Broadcast ----

    // 4.1 a broadcast can only be cancelled once
    static class NotAlreadyCancelled extends BroadcastCheck<LiveBroadcast> {
        @Override
        protected void checkRule(LiveBroadcast b) {
            if (b.getStatus() == LiveBroadcast.BroadcastStatus.CANCELLED) {
                throw new IllegalArgumentException("Broadcast #" + b.getId() + " is already cancelled.");
            }
        }
    }

    // 4.2 hasStarted: once a broadcast has started (or aired) it's too late to cancel
    static class NotStarted extends BroadcastCheck<LiveBroadcast> {
        @Override
        protected void checkRule(LiveBroadcast b) {
            if (b.getStatus() == LiveBroadcast.BroadcastStatus.AIRED || b.hasStarted()) {
                throw new IllegalArgumentException("Broadcast #" + b.getId()
                        + " has already aired, so it can't be cancelled.");
            }
        }
    }
}
