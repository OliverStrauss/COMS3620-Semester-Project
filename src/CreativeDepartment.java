import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

// Creative department: Book Match, View Matches, View Storylines and Conclude Storyline.
public class CreativeDepartment extends Department implements MedicalListener {
    public CreativeDepartment() {
        super("Creative");
    }

    // Observer: Medical took away clearance, so pull this wrestler from cards that haven't happened
    @Override
    public void clearanceChanged(Wrestler wrestler) {
        if (wrestler.hasMedicalClearance()) return; // only losing clearance matters
        List<Match> all = Match.loadAll();
        int pulled = 0;
        for (int i = 0; i < all.size(); i++) {
            Match m = all.get(i);
            Event e = Event.findById(m.getEventId());
            if (m.getStatus() != Match.Status.BOOKED || !m.involves(wrestler.getId())
                    || e == null || e.hasPassed()) continue;
            all.set(i, new Match(m.getId(), m.getEventId(), m.getWrestler1Id(), m.getWrestler2Id(),
                    m.getType(), m.getStorylineId(), m.getWinnerId(), Match.Status.PULLED));
            pulled++;
        }
        if (pulled == 0) return;
        try {
            Match.saveAll(all);
            System.out.println("Creative pulled " + pulled + " match(es) for " + wrestler.getRingName() + ".");
        } catch (IOException ex) {
            System.out.println("Could not pull matches: " + ex.getMessage());
        }
    }

    @Override
    protected List<String> getUseCases() {
        return List.of("Book Match", "View Matches", "View Storylines", "Conclude Storyline");
    }

    @Override
    protected void runUseCase(int choice, Scanner in) {
        switch (choice) {
            case 0 -> bookMatch(in);
            case 1 -> viewMatches();
            case 2 -> viewStorylines();
            case 3 -> concludeStoryline(in);
        }
    }

    // Conclude Storyline use case: ends an ACTIVE storyline so no more matches can be booked under it
    private void concludeStoryline(Scanner in) {
        List<Storyline> active = Storyline.getActive();
        if (active.isEmpty()) {
            System.out.println("No active storylines.");
            return;
        }
        Storyline s = askOption(in, "Storyline to conclude", active.toArray(new Storyline[0]));
        if (askOption(in, "Conclude \"" + s.getName() + "\"", new String[]{"Yes", "No"}).equals("No")) {
            System.out.println("Cancelled.");
            return;
        }
        System.out.println(saveConcluded(s.getId()));
    }

    // Marks the storyline CONCLUDED. Refused while it still has a booked match today or later,
    // since that match would be left pointing at a finished storyline
    private String saveConcluded(int storylineId) {
        List<Storyline> storylines = Storyline.loadAll();
        int index = -1;
        for (int i = 0; i < storylines.size(); i++) {
            if (storylines.get(i).getId() == storylineId) index = i;
        }
        if (index < 0) return "No storyline with ID " + storylineId + ".";
        Storyline s = storylines.get(index);
        if (s.getStatus() != Storyline.Status.ACTIVE) return s.getName() + " is already concluded.";

        int upcoming = 0;
        for (Match m : Match.loadAll()) {
            if (m.getStorylineId() != storylineId || m.getStatus() != Match.Status.BOOKED) continue;
            Event e = Event.findById(m.getEventId());
            if (e != null && !e.hasPassed()) upcoming++;
        }
        if (upcoming > 0) {
            return s.getName() + " still has " + upcoming + " upcoming match(es). Conclude it after they're wrestled.";
        }

        Storyline concluded = new Storyline(s.getId(), s.getName(), Storyline.Status.CONCLUDED);
        storylines.set(index, concluded);
        try {
            Storyline.saveAll(storylines);
        } catch (IOException e) {
            return "Could not save storyline: " + e.getMessage();
        }
        return "Concluded " + concluded;
    }

    // Book Match use case. Step numbers match the spec
    private void bookMatch(Scanner in) {
        // 2-3. Pick an upcoming scheduled event
        List<Event> events = new ArrayList<>(Event.getBookable());
        if (events.isEmpty()) {
            System.out.println("No upcoming scheduled events.");
            return;
        }
        Event event;
        while (true) {
            String[] labels = new String[events.size()];
            for (int i = 0; i < labels.length; i++) {
                Event e = events.get(i);
                labels[i] = String.format("#%d %s | %s | %s | %s | %d/%d matches", e.getId(), e.getName(),
                        e.getType(), e.getBrand(), e.getDate(), Match.forEvent(e.getId()).size(), e.getType().getMaxMatches());
            }
            event = events.get(askIndex(in, "Event", labels));
            String problem = eventProblem(event.getId());
            if (problem == null) break;
            System.out.println(problem);
            if (!event.isCardFull()) return; // 4a. not enough wrestlers ends the use case
            events.remove(event); // 3b. full card: list the others again
            if (events.isEmpty()) {
                System.out.println("Every upcoming event's card is full.");
                return;
            }
        }

        // 4-7. Pick two eligible wrestlers
        List<Wrestler> eligible = eligibleWrestlers(event);
        Wrestler w1 = askOption(in, "First wrestler", eligible.toArray(new Wrestler[0]));
        eligible.remove(w1);
        Wrestler w2 = askOption(in, "Opponent", eligible.toArray(new Wrestler[0]));

        // 8-9. Storyline, new storyline, or one-off
        List<Storyline> active = Storyline.getActive();
        String[] storyOptions = new String[active.size() + 2];
        for (int i = 0; i < active.size(); i++) {
            storyOptions[i] = active.get(i).getName();
        }
        storyOptions[active.size()] = "Start a new storyline";
        storyOptions[active.size() + 1] = "One-off match";
        int pick = askIndex(in, "Storyline", storyOptions);

        Integer storylineId = null;
        String newStorylineName = null;
        String storyLabel = "One-off";
        if (pick < active.size()) {
            storylineId = active.get(pick).getId();
            storyLabel = active.get(pick).getName();
        } else if (pick == active.size()) {
            String name = askText(in, "Storyline name: ", null);
            Storyline existing = Storyline.findActiveByName(name);
            if (existing != null) { // 9c
                System.out.println("\"" + existing.getName() + "\" already exists, using it.");
                storylineId = existing.getId();
                storyLabel = existing.getName();
            } else {
                newStorylineName = name;
                storyLabel = name + " (new)";
            }
        }

        // 10-11. Match type
        Match.Type type = askOption(in, "Match type", Match.Type.values());

        // 12-13. Planned finish
        int finish = askIndex(in, "Finish",
                new String[]{w1.getRingName() + " wins", w2.getRingName() + " wins", "No contest"});
        int winnerId = new int[]{w1.getId(), w2.getId(), 0}[finish];

        // 14-15. Show the match and confirm
        System.out.println("\nEvent:     " + event.getName() + " (" + event.getDate() + ")");
        System.out.println("Match:     " + w1.getRingName() + " vs " + w2.getRingName() + ", " + type);
        System.out.println("Storyline: " + storyLabel);
        System.out.println("Finish:    " + (winnerId == 0 ? "No contest" : (winnerId == w1.getId() ? w1 : w2).getRingName() + " wins"));
        if (askOption(in, "Confirm booking", new String[]{"Yes", "No"}).equals("No")) {
            System.out.println("Booking cancelled.");
            return;
        }

        // 16. Save
        System.out.println(saveMatch(event.getId(), w1.getId(), w2.getId(), type,
                storylineId, newStorylineName, winnerId));
    }

    // Every match, grouped by event
    private void viewMatches() {
        List<Match> matches = Match.loadAll();
        if (matches.isEmpty()) {
            System.out.println("No matches yet.");
            return;
        }
        matches.sort(Comparator.comparingInt(Match::getEventId));
        int lastEventId = -1;
        for (Match m : matches) {
            if (m.getEventId() != lastEventId) {
                lastEventId = m.getEventId();
                Event e = Event.findById(lastEventId);
                System.out.println("\n" + (e == null ? "Event #" + lastEventId : e.getName() + " (" + e.getDate() + ")") + ":");
            }
            System.out.println("  " + m);
        }
    }

    private void viewStorylines() {
        List<Storyline> storylines = Storyline.loadAll();
        if (storylines.isEmpty()) {
            System.out.println("No storylines yet.");
        }
        for (Storyline s : storylines) {
            System.out.println(s + " | " + s.matchCount() + " match(es)");
        }
    }

    // Why no match can be booked on this event, or null if one can
    private String eventProblem(int eventId) {
        Event event = Event.findById(eventId);
        if (event == null) return "No event with ID " + eventId + ".";
        if (event.getStatus() != Event.Status.SCHEDULED || !event.isUpcoming()) {
            return event.getName() + " isn't an upcoming scheduled event.";
        }
        if (event.isCardFull()) {
            return event.getName() + "'s card is full (" + event.getType().getMaxMatches() + " matches).";
        }
        if (eligibleWrestlers(event).size() < 2) {
            return event.getName() + " has fewer than two eligible wrestlers, so it can't be booked yet.";
        }
        return null;
    }

    // Wrestlers who could be put in a match on this event
    private List<Wrestler> eligibleWrestlers(Event e) {
        List<Wrestler> eligible = new ArrayList<>();
        for (Wrestler w : Wrestler.loadAll()) {
            if (isEligible(e, w)) eligible.add(w);
        }
        return eligible;
    }

    // Each check asks the class that owns the data (Information Expert)
    private boolean isEligible(Event e, Wrestler w) {
        return e.allowsBrand(w.getBrand())
                && w.canCompete()
                && Contract.hasActiveContract(w.getId(), e.getDate())
                && !Match.isBooked(w.getId(), e.getId());
    }

    // Books a match. storylineId null or 0 means one-off, unless newStorylineName is given,
    // which starts that storyline (or reuses the ACTIVE one with the same name).
    // winnerId 0 means no contest
    private String saveMatch(int eventId, int w1, int w2, Match.Type type, Integer storylineId,
                            String newStorylineName, int winnerId) {
        // Check every rule again: the UI's lists may be stale by now
        String problem = eventProblem(eventId);
        if (problem != null) return problem;
        Event event = Event.findById(eventId);

        if (w1 == w2) return "A wrestler can't face themselves.";
        for (int id : new int[]{w1, w2}) {
            Wrestler w = Wrestler.findById(id);
            if (w == null) return "No wrestler with ID " + id + ".";
            if (!isEligible(event, w)) return w.getRingName() + " can't be booked on " + event.getName() + ".";
        }
        if (winnerId != 0 && winnerId != w1 && winnerId != w2) {
            return "Winner must be one of the two wrestlers, or no contest.";
        }

        int storyId = 0; // one-off
        String note = "";
        if (newStorylineName != null) {
            if (newStorylineName.isBlank()) return "Storyline needs a name.";
            Storyline existing = Storyline.findActiveByName(newStorylineName);
            if (existing != null) {
                storyId = existing.getId();
                note = "Using existing " + existing + "\n";
            }
        } else if (storylineId != null && storylineId != 0) {
            Storyline s = Storyline.findById(storylineId);
            if (s == null || s.getStatus() != Storyline.Status.ACTIVE) {
                return "No active storyline with ID " + storylineId + ".";
            }
            storyId = storylineId;
        }

        // Everything checked. Get IDs last, so bad input never uses one up
        if (newStorylineName != null && storyId == 0) {
            Storyline s = new Storyline(IdGenerator.nextId(Storyline.FILE), newStorylineName.trim(), Storyline.Status.ACTIVE);
            try {
                CsvWriter.appendRow(Storyline.FILE, s.toRow());
            } catch (IOException e) {
                return "Could not save storyline: " + e.getMessage();
            }
            storyId = s.getId();
            note = "Started " + s + "\n";
        }

        Match match = new Match(IdGenerator.nextId(Match.FILE), eventId, w1, w2, type, storyId, winnerId, Match.Status.BOOKED);
        try {
            CsvWriter.appendRow(Match.FILE, match.toRow());
        } catch (IOException e) {
            // A storyline started above stays saved; it's ACTIVE and can be booked again
            return note + "Could not save match: " + e.getMessage();
        }
        return note + "Booked " + match;
    }

  

}
