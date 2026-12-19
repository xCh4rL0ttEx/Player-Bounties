package info.xcharlottex.playerbounties;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;

/** Everything read from config.yml. */
record Settings(
        double minAmount,
        double maxAmount,
        int cooldownSeconds,
        boolean allowOfflineTargets,
        boolean blockSameIp,
        boolean refundOnRemove,
        boolean broadcastPlaced,
        boolean broadcastClaimed,
        String claimSound,
        boolean joinWarning,
        Component prefix,
        Component menuTitle,
        Map<String, String> messages) {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    static Settings from(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection section = config.getConfigurationSection("messages");
        if (section != null) {
            for (String key : section.getKeys(false)) messages.put(key, section.getString(key, ""));
        }
        return new Settings(
                Math.max(0.01, config.getDouble("min-amount", 100)),
                Math.max(0, config.getDouble("max-amount", 0)),
                Math.max(0, config.getInt("cooldown-seconds", 60)),
                config.getBoolean("allow-offline-targets", true),
                config.getBoolean("block-same-ip", true),
                config.getBoolean("refund-on-remove", true),
                config.getBoolean("broadcast-placed", true),
                config.getBoolean("broadcast-claimed", true),
                config.getString("claim-sound", ""),
                config.getBoolean("join-warning", true),
                MINI.deserialize(config.getString("prefix", "[Bounties]")),
                MINI.deserialize(config.getString("menu-title", "Bounty Board")),
                Map.copyOf(messages));
    }

    Component message(String key, TagResolver... tags) {
        return MINI.deserialize(messages.getOrDefault(key, key), tags);
    }
}
