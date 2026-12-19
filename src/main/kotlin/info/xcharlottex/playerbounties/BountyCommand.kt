package info.xcharlottex.playerbounties

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player
import java.util.UUID

/** The /bounty command. */
internal class BountyCommand(private val plugin: PlayerBounties) : TabExecutor {

    private val actions = listOf("set", "check", "top", "remove", "reload")
    private val lastPlaced = HashMap<UUID, Long>()

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty()) {
            if (sender is Player) BountyBoard(plugin, sender).open() else top(sender)
            return true
        }
        when (args[0].lowercase()) {
            "set", "place" -> if (args.size == 3) set(sender, args[1], args[2]) else return false
            "check" -> check(sender, args.getOrNull(1))
            "top", "list" -> top(sender)
            "remove" -> if (args.size == 2) admin(sender) { remove(sender, args[1]) } else return false
            "reload" -> admin(sender) { reload(sender) }
            else -> return false
        }
        return true
    }

    private fun admin(sender: CommandSender, action: () -> Unit) {
        if (sender.hasPermission("bounties.admin")) action() else say(sender, "no-permission")
    }

    private fun set(sender: CommandSender, name: String, amountText: String) {
        val settings = plugin.settings()
        if (sender !is Player) return say(sender, "players-only")
        if (!sender.hasPermission("bounties.set")) return say(sender, "no-permission")
        val economy = plugin.economy() ?: return say(sender, "no-economy")

        val target = findPlayer(name, settings.allowOfflineTargets)
        if (target == null) {
            val seen = Bukkit.getOfflinePlayerIfCached(name)
            return say(sender, if (seen != null && seen.hasPlayedBefore()) "offline" else "no-player", unparsed("target", name))
        }
        val targetName = target.name ?: name
        if (target.uniqueId == sender.uniqueId) return say(sender, "self")
        if (target.player?.hasPermission("bounties.exempt") == true) return say(sender, "exempt", unparsed("target", targetName))

        val amount = Money.parse(amountText)
        if (amount.isEmpty) return say(sender, "bad-amount")
        val value = amount.asDouble
        if (value < settings.minAmount) return say(sender, "too-low", unparsed("amount", plugin.format(settings.minAmount)))
        if (settings.maxAmount > 0 && value > settings.maxAmount) {
            return say(sender, "too-high", unparsed("amount", plugin.format(settings.maxAmount)))
        }

        val waitLeft = secondsLeft(sender)
        if (waitLeft > 0) return say(sender, "cooldown", unparsed("seconds", waitLeft.toString()))

        if (!economy.has(sender, value)) return say(sender, "not-enough", unparsed("amount", plugin.format(value)))
        if (!economy.withdrawPlayer(sender, value).transactionSuccess()) return say(sender, "payment-failed")

        val book = plugin.book()
        book.add(target.uniqueId, targetName, Bounty(sender.uniqueId, sender.name, value, System.currentTimeMillis()))
        plugin.save()
        lastPlaced[sender.uniqueId] = System.currentTimeMillis()

        val tags = arrayOf<TagResolver>(
            unparsed("placer", sender.name),
            unparsed("target", targetName),
            unparsed("amount", plugin.format(value)),
            unparsed("total", plugin.format(book.total(target.uniqueId)))
        )
        if (settings.broadcastPlaced) {
            plugin.broadcast(settings.message("placed", *tags))
        } else {
            say(sender, "placed-you", *tags)
            target.player?.let { say(it, "placed-on-you", *tags) }
        }
    }

    private fun secondsLeft(player: Player): Long {
        if (player.hasPermission("bounties.nocooldown")) return 0
        val last = lastPlaced[player.uniqueId] ?: return 0
        val left = plugin.settings().cooldownSeconds * 1000L - (System.currentTimeMillis() - last)
        return if (left > 0) (left + 999) / 1000 else 0
    }

    private fun check(sender: CommandSender, name: String?) {
        val target: OfflinePlayer = when {
            name != null -> findPlayer(name, true) ?: return say(sender, "no-player", unparsed("target", name))
            sender is Player -> sender
            else -> return say(sender, "players-only")
        }
        val book = plugin.book()
        val targetName = target.name ?: name ?: "?"
        if (!book.has(target.uniqueId)) return say(sender, "check-none", unparsed("target", targetName))
        say(sender, "check",
            unparsed("target", targetName),
            unparsed("total", plugin.format(book.total(target.uniqueId))),
            unparsed("bounties", Money.bounties(book.count(target.uniqueId))))
    }

    private fun top(sender: CommandSender) {
        val ranked = plugin.book().ranked()
        if (ranked.isEmpty()) return say(sender, "top-none")
        say(sender, "top-header")
        ranked.take(10).forEachIndexed { i, wanted ->
            say(sender, "top-line",
                unparsed("place", (i + 1).toString()),
                unparsed("target", wanted.name),
                unparsed("total", plugin.format(wanted.total())))
        }
    }

    private fun remove(sender: CommandSender, name: String) {
        val book = plugin.book()
        val wanted = book.findByName(name) ?: return say(sender, "check-none", unparsed("target", name))
        val removed = book.removeAll(wanted.id)
        plugin.save()

        var refunded = 0.0
        val economy = plugin.economy()
        if (plugin.settings().refundOnRemove && economy != null) {
            for (bounty in removed) {
                if (economy.depositPlayer(Bukkit.getOfflinePlayer(bounty.placer), bounty.amount).transactionSuccess()) {
                    refunded += bounty.amount
                }
            }
        }
        say(sender, "removed", unparsed("target", wanted.name), unparsed("amount", plugin.format(refunded)))
    }

    private fun reload(sender: CommandSender) {
        plugin.load()
        say(sender, "reloaded")
    }

    /** Online first, then anyone who has played here before if that's allowed. */
    private fun findPlayer(name: String, allowOffline: Boolean): OfflinePlayer? {
        Bukkit.getPlayerExact(name)?.let { return it }
        if (!allowOffline) return null
        val offline = Bukkit.getOfflinePlayerIfCached(name) ?: return null
        return if (offline.hasPlayedBefore()) offline else null
    }

    private fun say(to: CommandSender, key: String, vararg tags: TagResolver) {
        plugin.tell(to, plugin.settings().message(key, *tags))
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> {
        val typed = args.last().lowercase()
        val options = when (args.size) {
            1 -> actions.filter { it != "remove" && it != "reload" || sender.hasPermission("bounties.admin") }
            2 -> when (args[0].lowercase()) {
                "set", "place", "check" -> Bukkit.getOnlinePlayers().filter { it != sender }.map { it.name }
                "remove" -> if (sender.hasPermission("bounties.admin")) plugin.book().ranked().map { it.name } else emptyList()
                else -> emptyList()
            }
            3 -> if (args[0].lowercase() in listOf("set", "place")) listOf("500", "1k", "5k", "10k") else emptyList()
            else -> emptyList()
        }
        return options.filter { it.lowercase().startsWith(typed) }
    }
}
