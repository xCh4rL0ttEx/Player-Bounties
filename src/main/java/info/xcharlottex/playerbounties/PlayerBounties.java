package info.xcharlottex.playerbounties;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlayerBounties extends JavaPlugin {

    private Settings settings;
    private BountyStore store;
    private Economy economy;

    @Override
    public void onEnable() {
        load();
        store = new BountyStore(this);
        store.load();
        getServer().getPluginManager().registerEvents(new BountyListener(this), this);
        getCommand("bounty").setExecutor(new BountyCommand(this));
        // economy plugins can finish loading after us, so look once everything is up
        Bukkit.getScheduler().runTask(this, () -> {
            if (economy() == null) getLogger().warning("No economy plugin found. Bounties need Vault and an economy plugin.");
            else getLogger().info("Using " + economy.getName() + " for money. " + Money.bounties(store.book().all().stream().mapToInt(w -> w.bounties.size()).sum()) + " loaded.");
        });
    }

    @Override
    public void onDisable() {
        if (store != null) store.save();
    }

    void load() {
        saveDefaultConfig();
        reloadConfig();
        // adds settings from newer versions to an older config.yml
        getConfig().options().copyDefaults(true);
        saveConfig();
        settings = Settings.from(getConfig());
    }

    Settings settings() {
        return settings;
    }

    BountyBook book() {
        return store.book();
    }

    void save() {
        store.save();
    }

    /** Null if there's no economy plugin. */
    Economy economy() {
        if (economy == null) {
            RegisteredServiceProvider<Economy> provider = getServer().getServicesManager().getRegistration(Economy.class);
            if (provider != null) economy = provider.getProvider();
        }
        return economy;
    }

    String format(double amount) {
        Economy eco = economy();
        return eco != null ? eco.format(amount) : String.format("%,.2f", amount);
    }

    void tell(CommandSender to, Component message) {
        to.sendMessage(Component.textOfChildren(settings.prefix(), Component.space(), message).colorIfAbsent(NamedTextColor.GRAY));
    }

    void broadcast(Component message) {
        Bukkit.getOnlinePlayers().forEach(player -> tell(player, message));
        tell(Bukkit.getConsoleSender(), message);
    }
}
