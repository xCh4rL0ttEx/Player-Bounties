package info.xcharlottex.playerbounties;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BountyBookTest {

    private final UUID steve = UUID.randomUUID();
    private final UUID alex = UUID.randomUUID();
    private final UUID sam = UUID.randomUUID();

    private Bounty from(UUID placer, String name, double amount) {
        return new Bounty(placer, name, amount, 0);
    }

    @Test
    void bountiesStack() {
        BountyBook book = new BountyBook();
        book.add(steve, "Steve", from(alex, "Alex", 500));
        book.add(steve, "Steve", from(sam, "Sam", 250.5));
        assertEquals(750.5, book.total(steve));
        assertEquals(2, book.count(steve));
    }

    @Test
    void killerCantClaimTheirOwn() {
        BountyBook book = new BountyBook();
        book.add(steve, "Steve", from(alex, "Alex", 500));
        book.add(steve, "Steve", from(sam, "Sam", 300));

        List<Bounty> claimed = book.claim(steve, alex);
        assertEquals(300, BountyBook.sum(claimed));
        assertTrue(book.has(steve));
        assertEquals(500, book.total(steve));

        assertTrue(book.claim(steve, alex).isEmpty());
        assertEquals(500, BountyBook.sum(book.claim(steve, sam)));
        assertFalse(book.has(steve));
    }

    @Test
    void rankedHighestFirst() {
        BountyBook book = new BountyBook();
        book.add(steve, "Steve", from(sam, "Sam", 100));
        book.add(alex, "Alex", from(sam, "Sam", 900));
        assertEquals("Alex", book.ranked().get(0).name);
        assertEquals(1000, book.grandTotal());
    }

    @Test
    void findsByNameAndRenames() {
        BountyBook book = new BountyBook();
        book.add(steve, "Steve", from(alex, "Alex", 100));
        assertEquals(steve, book.findByName("steve").id);
        book.rename(steve, "Steve2");
        assertEquals(steve, book.findByName("STEVE2").id);
    }

    @Test
    void biggestPlacerAddsUp() {
        BountyBook book = new BountyBook();
        book.add(steve, "Steve", from(alex, "Alex", 300));
        book.add(steve, "Steve", from(sam, "Sam", 400));
        book.add(steve, "Steve", from(alex, "Alex", 200));
        assertEquals("Alex", book.get(steve).biggestPlacer());
    }
}
