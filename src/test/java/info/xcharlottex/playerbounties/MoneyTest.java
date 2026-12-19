package info.xcharlottex.playerbounties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {

    @Test
    void readsShortAmounts() {
        assertEquals(500, Money.parse("500").getAsDouble());
        assertEquals(2500, Money.parse("2.5k").getAsDouble());
        assertEquals(1_000_000, Money.parse("1M").getAsDouble());
        assertEquals(1000, Money.parse("$1,000").getAsDouble());
        assertEquals(10.13, Money.parse("10.125").getAsDouble());
    }

    @Test
    void rejectsBadAmounts() {
        for (String bad : new String[] {"", "abc", "-5", "0", "NaN", "Infinity", "1e9", "0x10", "k", "1.5.5"}) {
            assertTrue(Money.parse(bad).isEmpty(), bad);
        }
    }

    @Test
    void bountyWording() {
        assertEquals("1 bounty", Money.bounties(1));
        assertEquals("3 bounties", Money.bounties(3));
    }
}
