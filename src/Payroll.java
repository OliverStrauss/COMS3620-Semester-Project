import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Talent pay, modeled on how WWE reportedly pays its wrestlers:
 *  - A contract's yearlySalary is the "downside guarantee". It's paid out weekly (1/52 a week),
 *    injured or not.
 *  - Every match a wrestler works adds an appearance credit to their "bucket". When a contract
 *    year ends, if the bucket is bigger than that year's guarantee, the difference is paid once.
 *    For most wrestlers it never is.
 * Money moves through FinanceDepartment (the facade over Bank and the transaction log).
 * Each payment is also a line in Data/Payroll.txt, like 2,2026-11-30,WEEKLY,16346.15,
 * so the same week or contract year is never paid twice.
 */
public class Payroll {
    public static final String FILE = "Data/Payroll.txt";

    // Dollars per match worked. Former wrestlers describe roughly $1,000 an appearance
    public static final long APPEARANCE_CREDIT = 1_000;

    // WEEKLY: a week of the guarantee. BUCKET: a contract year's appearance credits over the guarantee
    public enum Kind { WEEKLY, BUCKET }

    // --- Weekly guarantee ---

    // The Monday of the week this date is in. Payroll weeks run Monday to Sunday
    public static LocalDate weekOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // One week of the downside guarantee, rounded to the cent
    public static double weeklyPay(Contract c) {
        return Math.round(c.getYearlySalary() * 100 / 52.0) / 100.0;
    }

    // Contracts that cover any day of the week starting on weekStart and haven't been paid for it.
    // A released wrestler's contract ends on the release date, so they drop off by themselves
    // ponytail: a contract that only covers part of the week gets a full week, prorate if that matters
    public static List<Contract> unpaidForWeek(LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(7);
        List<Contract> due = new ArrayList<>();
        for (Contract c : Contract.loadAll()) {
            boolean overlaps = c.getStartDate().isBefore(weekEnd) && c.getEndDate().isAfter(weekStart);
            if (overlaps && !isPaid(c.getId(), weekStart, Kind.WEEKLY)) due.add(c);
        }
        return due;
    }

    // Pays a week of the guarantee to every contract that's due. Refused if the bank can't cover all of it
    public static String payWeek(LocalDate weekStart) {
        List<Contract> due = unpaidForWeek(weekStart);
        if (due.isEmpty()) return "Every contract is already paid for the week of " + weekStart + ".";

        double total = 0;
        for (Contract c : due) total += weeklyPay(c);
        FinanceDepartment finance = FinanceDepartment.getInstance();
        if (finance.getCurrentBalance() < total) {
            return String.format("Payroll is $%,.2f but the bank has $%,.2f. Nobody was paid.",
                    total, finance.getCurrentBalance());
        }

        StringBuilder out = new StringBuilder();
        for (Contract c : due) {
            String result = pay(c, weekStart, Kind.WEEKLY, weeklyPay(c),
                    "Week of " + weekStart + " pay: " + wrestlerName(c));
            out.append(result).append('\n');
            if (!result.startsWith("Paid")) break; // stop, so a rerun picks up where this left off
        }
        return out.append(String.format("Bank balance: $%,.2f", finance.getCurrentBalance())).toString();
    }

    // --- Contract year bucket ---

    // One contract year: start to end (end not included), and the matches worked in it
    public record ContractYear(Contract contract, LocalDate start, LocalDate end, int appearances) {
        public long credits() {
            return appearances * APPEARANCE_CREDIT;
        }

        // The year's guarantee. A year cut short by the contract ending gets a prorated share
        public double guarantee() {
            double share = (double) ChronoUnit.DAYS.between(start, end)
                    / ChronoUnit.DAYS.between(start, start.plusYears(1));
            return Math.round(contract.getYearlySalary() * share * 100) / 100.0;
        }

        // Bucket balance: credits minus guarantee. Usually negative
        public double balance() {
            return credits() - guarantee();
        }

        public boolean isOver() {
            return !end.isAfter(LocalDate.now());
        }

        public boolean isPaid() {
            return Payroll.isPaid(contract.getId(), start, Kind.BUCKET);
        }

        // Over, bucket beat the guarantee, and not paid yet
        public boolean isPayable() {
            return isOver() && balance() > 0 && !isPaid();
        }

        @Override
        public String toString() {
            String state = !isOver() ? "In progress"
                    : isPaid() ? "Overage paid"
                    : balance() > 0 ? "Overage due"
                    : "Guarantee covered it";
            return String.format("%s to %s | %d match(es) = $%,d credits | guarantee $%,.2f | bucket $%,.2f | %s",
                    start, end, appearances, credits(), guarantee(), balance(), state);
        }
    }

    // Every contract year that has started, oldest first
    public static List<ContractYear> years(Contract c) {
        List<ContractYear> years = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int n = 0; ; n++) {
            LocalDate start = c.getStartDate().plusYears(n);
            if (!start.isBefore(c.getEndDate()) || start.isAfter(today)) break;
            LocalDate end = c.getStartDate().plusYears(n + 1);
            if (end.isAfter(c.getEndDate())) end = c.getEndDate();
            years.add(new ContractYear(c, start, end, appearances(c.getWrestlerId(), start, end)));
        }
        return years;
    }

    // Matches this wrestler actually worked from start up to end: still BOOKED (not pulled)
    // and on an event that has already happened
    public static int appearances(int wrestlerId, LocalDate start, LocalDate end) {
        int count = 0;
        for (Match m : Match.loadAll()) {
            if (m.getStatus() != Match.Status.BOOKED || !m.involves(wrestlerId)) continue;
            Event e = Event.findById(m.getEventId());
            if (e == null || !e.hasPassed()) continue;
            if (!e.getDate().isBefore(start) && e.getDate().isBefore(end)) count++;
        }
        return count;
    }

    // Pays every finished contract year whose bucket beat the guarantee
    public static String payOverages(Contract c) {
        StringBuilder out = new StringBuilder();
        for (ContractYear y : years(c)) {
            if (!y.isPayable()) continue;
            String result = pay(c, y.start(), Kind.BUCKET, y.balance(),
                    "Contract year " + y.start() + " to " + y.end() + " bucket overage: " + wrestlerName(c));
            out.append(result).append('\n');
            if (!result.startsWith("Paid")) break;
        }
        return out.isEmpty() ? "No overage is due on contract #" + c.getId() + "." : out.toString().trim();
    }

    // --- Shared ---

    // Withdraws through Finance, then records the payment so it's never made twice
    private static String pay(Contract c, LocalDate periodStart, Kind kind, double amount, String description) {
        if (FinanceDepartment.getInstance().processWithdrawal(description, amount) == null) {
            return "Bank refused $" + String.format("%,.2f", amount) + " for " + wrestlerName(c) + ". Stopped.";
        }
        try {
            CsvWriter.appendRow(FILE, List.of(c.getId(), periodStart, kind, amount));
        } catch (IOException e) {
            return "Paid " + wrestlerName(c) + " but could not record it in " + FILE + " (" + e.getMessage()
                    + "). Add the line by hand before running payroll again, or they'll be paid twice.";
        }
        return String.format("Paid %s $%,.2f (contract #%d)", wrestlerName(c), amount, c.getId());
    }

    private static boolean isPaid(int contractId, LocalDate periodStart, Kind kind) {
        if (!new File(FILE).exists()) return false; // CsvParser prints an error for missing files
        for (ArrayList<Object> row : CsvParser.parsecsv(FILE)) {
            if (row.get(0) == null) continue; // blank line
            if (String.valueOf(row.get(0)).equals(String.valueOf(contractId))
                    && String.valueOf(row.get(1)).equals(periodStart.toString())
                    && String.valueOf(row.get(2)).equals(kind.name())) return true;
        }
        return false;
    }

    private static String wrestlerName(Contract c) {
        Wrestler w = Wrestler.findById(c.getWrestlerId());
        return w == null ? "Wrestler #" + c.getWrestlerId() : w.getRingName();
    }
}
