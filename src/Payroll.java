import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Weekly talent payroll, modeled on how WWE reportedly pays its wrestlers:
 * a contract's yearlySalary is the "downside guarantee", paid out weekly (1/52 a week), injured or not.
 * Money moves through FinanceDepartment (the facade over Bank and the transaction log).
 * Each payment is also a line in Data/Payroll.txt, like 2,2026-11-30,16346.15,
 * so the same week is never paid twice.
 */
public class Payroll {
    public static final String FILE = "Data/Payroll.txt";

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
            if (overlaps && !isPaid(c.getId(), weekStart)) due.add(c);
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
            double amount = weeklyPay(c);
            String name = wrestlerName(c);
            // Withdraw through Finance, then record the payment so it's never made twice
            if (finance.processWithdrawal("Week of " + weekStart + " pay: " + name, amount) == null) {
                out.append(String.format("Bank refused $%,.2f for %s. Stopped; run payroll again to pay the rest.%n", amount, name));
                break;
            }
            try {
                CsvWriter.appendRow(FILE, List.of(c.getId(), weekStart, amount));
            } catch (IOException e) {
                out.append("Paid ").append(name).append(" but could not record it in ").append(FILE)
                        .append(" (").append(e.getMessage())
                        .append("). Add the line by hand before running payroll again, or they'll be paid twice.\n");
                break;
            }
            out.append(String.format("Paid %s $%,.2f (contract #%d)%n", name, amount, c.getId()));
        }
        return out.append(String.format("Bank balance: $%,.2f", finance.getCurrentBalance())).toString();
    }

    private static boolean isPaid(int contractId, LocalDate weekStart) {
        if (!new File(FILE).exists()) return false; // CsvParser prints an error for missing files
        for (ArrayList<Object> row : CsvParser.parsecsv(FILE)) {
            if (row.get(0) == null) continue; // blank line
            if (String.valueOf(row.get(0)).equals(String.valueOf(contractId))
                    && String.valueOf(row.get(1)).equals(weekStart.toString())) return true;
        }
        return false;
    }

    private static String wrestlerName(Contract c) {
        Wrestler w = Wrestler.findById(c.getWrestlerId());
        return w == null ? "Wrestler #" + c.getWrestlerId() : w.getRingName();
    }
}
