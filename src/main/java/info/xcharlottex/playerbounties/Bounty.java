package info.xcharlottex.playerbounties;

import java.util.UUID;

/** One bounty, placed by one player. */
record Bounty(UUID placer, String placerName, double amount, long placedAt) {
}
