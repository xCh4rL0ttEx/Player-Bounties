package info.xcharlottex.playerbounties;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every bounty, grouped by the player they are on. */
final class BountyBook {

    /** A wanted player and the bounties on them. */
    static final class Wanted {
        final UUID id;
        String name;
        final List<Bounty> bounties = new ArrayList<>();

        Wanted(UUID id, String name) {
            this.id = id;
            this.name = name;
        }

        double total() {
            return Money.round(bounties.stream().mapToDouble(Bounty::amount).sum());
        }

        /** The placer who put up the most, added together. */
        String biggestPlacer() {
            Map<String, Double> byPlacer = new LinkedHashMap<>();
            for (Bounty b : bounties) byPlacer.merge(b.placerName(), b.amount(), Double::sum);
            return byPlacer.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
        }
    }

    private final Map<UUID, Wanted> wanted = new LinkedHashMap<>();

    void add(UUID target, String targetName, Bounty bounty) {
        Wanted w = wanted.computeIfAbsent(target, id -> new Wanted(id, targetName));
        w.name = targetName;
        w.bounties.add(bounty);
    }

    boolean has(UUID target) {
        return wanted.containsKey(target);
    }

    double total(UUID target) {
        Wanted w = wanted.get(target);
        return w == null ? 0 : w.total();
    }

    int count(UUID target) {
        Wanted w = wanted.get(target);
        return w == null ? 0 : w.bounties.size();
    }

    Wanted get(UUID target) {
        return wanted.get(target);
    }

    Wanted findByName(String name) {
        for (Wanted w : wanted.values()) {
            if (w.name.equalsIgnoreCase(name)) return w;
        }
        return null;
    }

    /** Keeps the saved name right if a player changes theirs. */
    void rename(UUID target, String name) {
        Wanted w = wanted.get(target);
        if (w != null) w.name = name;
    }

    /** Takes off the bounties the killer can have. Ones they placed themselves stay. */
    List<Bounty> claim(UUID target, UUID killer) {
        Wanted w = wanted.get(target);
        if (w == null) return List.of();
        List<Bounty> claimed = new ArrayList<>();
        w.bounties.removeIf(b -> {
            if (b.placer().equals(killer)) return false;
            claimed.add(b);
            return true;
        });
        if (w.bounties.isEmpty()) wanted.remove(target);
        return claimed;
    }

    List<Bounty> removeAll(UUID target) {
        Wanted w = wanted.remove(target);
        return w == null ? List.of() : List.copyOf(w.bounties);
    }

    /** Highest total first. */
    List<Wanted> ranked() {
        List<Wanted> list = new ArrayList<>(wanted.values());
        list.sort(Comparator.comparingDouble(Wanted::total).reversed()
                .thenComparing(w -> w.name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    Collection<Wanted> all() {
        return wanted.values();
    }

    double grandTotal() {
        return Money.round(wanted.values().stream().mapToDouble(Wanted::total).sum());
    }

    void clear() {
        wanted.clear();
    }

    static double sum(List<Bounty> bounties) {
        return Money.round(bounties.stream().mapToDouble(Bounty::amount).sum());
    }
}
