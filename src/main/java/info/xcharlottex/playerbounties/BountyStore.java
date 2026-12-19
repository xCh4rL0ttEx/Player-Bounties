package info.xcharlottex.playerbounties;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;

/** Saves bounties to bounties.yml so they last through restarts. */
final class BountyStore {

    private final PlayerBounties plugin;
    private final File file;
    private final BountyBook book = new BountyBook();

    BountyStore(PlayerBounties plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bounties.yml");
    }

    BountyBook book() {
        return book;
    }

    void load() {
        book.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection all = yaml.getConfigurationSection("bounties");
        if (all == null) return;

        for (String targetKey : all.getKeys(false)) {
            ConfigurationSection target = all.getConfigurationSection(targetKey);
            UUID targetId = uuid(targetKey);
            if (target == null || targetId == null) continue;
            String name = target.getString("name", "Unknown");
            ConfigurationSection list = target.getConfigurationSection("list");
            if (list == null) continue;
            for (String key : list.getKeys(false)) {
                ConfigurationSection b = list.getConfigurationSection(key);
                UUID placer = b == null ? null : uuid(b.getString("placer"));
                if (placer == null) continue;
                book.add(targetId, name, new Bounty(placer, b.getString("placer-name", "Unknown"),
                        b.getDouble("amount"), b.getLong("time")));
            }
        }
    }

    void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (BountyBook.Wanted w : book.all()) {
            String path = "bounties." + w.id;
            yaml.set(path + ".name", w.name);
            int i = 0;
            for (Bounty b : w.bounties) {
                String at = path + ".list." + i++;
                yaml.set(at + ".placer", b.placer().toString());
                yaml.set(at + ".placer-name", b.placerName());
                yaml.set(at + ".amount", b.amount());
                yaml.set(at + ".time", b.placedAt());
            }
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Couldn't save bounties.yml", e);
        }
    }

    private static UUID uuid(String text) {
        try {
            return text == null ? null : UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
