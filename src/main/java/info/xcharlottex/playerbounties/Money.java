package info.xcharlottex.playerbounties;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/** Reading amounts like 500, 2.5k or 1m. */
final class Money {

    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private Money() {
    }

    static OptionalDouble parse(String text) {
        if (text == null) return OptionalDouble.empty();
        String s = text.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("$", "");
        if (s.isEmpty()) return OptionalDouble.empty();

        double times = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') times = 1_000;
        else if (last == 'm') times = 1_000_000;
        else if (last == 'b') times = 1_000_000_000;
        if (times != 1) s = s.substring(0, s.length() - 1);

        if (!NUMBER.matcher(s).matches()) return OptionalDouble.empty();
        double amount = round(Double.parseDouble(s) * times);
        return amount > 0 ? OptionalDouble.of(amount) : OptionalDouble.empty();
    }

    /** Two decimal places, like most server money. */
    static double round(double amount) {
        return Math.round(amount * 100) / 100.0;
    }

    /** "1 bounty" or "3 bounties". */
    static String bounties(int count) {
        return count + (count == 1 ? " bounty" : " bounties");
    }
}
