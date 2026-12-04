// Company-wide brand. Wrestlers, events and shows each belong to one
public enum Brand {
    RAW, SMACKDOWN, NXT;

    // NXT is developmental, everything else is main roster
    public boolean isMainRoster() {
        return this != NXT;
    }
}
