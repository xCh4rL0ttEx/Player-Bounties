package info.xcharlottex.playerbounties

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerJoinEvent

/** Pays out on kills, warns wanted players when they join, and runs the board clicks. */
internal class BountyListener(private val plugin: PlayerBounties) : Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onDeath(event: PlayerDeathEvent) {
        val target = event.entity
        val killer = target.killer ?: return
        val book = plugin.book()
        if (killer == target || !book.has(target.uniqueId)) return
        if (!killer.hasPermission("bounties.claim")) return

        val settings = plugin.settings()
        if (settings.blockSameIp && sameConnection(killer, target)) {
            plugin.tell(killer, settings.message("same-ip", unparsed("target", target.name)))
            return
        }
        val economy = plugin.economy() ?: return

        val claimed = book.claim(target.uniqueId, killer.uniqueId)
        if (claimed.isEmpty()) {
            plugin.tell(killer, settings.message("own-bounty"))
            return
        }
        val amount = BountyBook.sum(claimed)
        if (!economy.depositPlayer(killer, amount).transactionSuccess()) {
            // put them back so nothing is lost
            claimed.forEach { book.add(target.uniqueId, target.name, it) }
            plugin.tell(killer, settings.message("payment-failed"))
            return
        }
        plugin.save()

        val tags = arrayOf<TagResolver>(
            unparsed("killer", killer.name),
            unparsed("target", target.name),
            unparsed("amount", plugin.format(amount))
        )
        if (settings.broadcastClaimed) plugin.broadcast(settings.message("claimed", *tags))
        else plugin.tell(killer, settings.message("claimed-you", *tags))

        if (settings.claimSound.isNotBlank()) killer.playSound(killer.location, settings.claimSound, 1f, 1f)
    }

    private fun sameConnection(a: Player, b: Player): Boolean {
        val first = a.address?.address?.hostAddress ?: return false
        return first == b.address?.address?.hostAddress
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        val book = plugin.book()
        if (!book.has(player.uniqueId)) return
        book.rename(player.uniqueId, player.name)
        if (!plugin.settings().joinWarning) return
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            if (player.isOnline && book.has(player.uniqueId)) {
                plugin.tell(player, plugin.settings().message("join", unparsed("total", plugin.format(book.total(player.uniqueId)))))
            }
        }, 40L)
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val board = event.inventory.getHolder(false) as? BountyBoard ?: return
        event.isCancelled = true
        if (event.rawSlot < event.inventory.size) board.click(event.rawSlot)
    }

    @EventHandler
    fun onDrag(event: InventoryDragEvent) {
        if (event.inventory.getHolder(false) is BountyBoard) event.isCancelled = true
    }
}
