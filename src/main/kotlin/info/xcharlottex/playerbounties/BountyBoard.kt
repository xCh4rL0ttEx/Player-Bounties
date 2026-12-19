package info.xcharlottex.playerbounties

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.Component.text
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The /bounty menu, a head for each wanted player, highest reward first. */
internal class BountyBoard(private val plugin: PlayerBounties, private val viewer: Player) : InventoryHolder {

    private companion object {
        const val PER_PAGE = 45
        const val BACK = 45
        const val INFO = 49
        const val NEXT = 53
    }

    private val inventory: Inventory = Bukkit.createInventory(this, PER_PAGE + 9, plugin.settings().menuTitle())
    private var page = 0

    override fun getInventory() = inventory

    fun open() {
        fill()
        viewer.openInventory(inventory)
    }

    fun click(slot: Int) {
        when (slot) {
            BACK -> if (page > 0) page--
            NEXT -> page++
            else -> return
        }
        fill()
    }

    private fun fill() {
        val ranked = plugin.book().ranked()
        val pages = maxOf(1, (ranked.size + PER_PAGE - 1) / PER_PAGE)
        page = page.coerceIn(0, pages - 1)
        val shown = ranked.drop(page * PER_PAGE).take(PER_PAGE)

        for (slot in 0 until PER_PAGE) {
            inventory.setItem(slot, shown.getOrNull(slot)?.let { head(it, page * PER_PAGE + slot + 1) })
        }
        if (ranked.isEmpty()) {
            inventory.setItem(22, item(Material.PAPER, text("No bounties yet", NamedTextColor.WHITE),
                line("Put one up with"), line("/bounty set <player> <amount>")))
        }

        for (slot in PER_PAGE until inventory.size) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Component.empty()))
        }
        if (page > 0) inventory.setItem(BACK, item(Material.ARROW, text("Back", NamedTextColor.WHITE), line("Page $page of $pages")))
        if (page < pages - 1) inventory.setItem(NEXT, item(Material.ARROW, text("Next", NamedTextColor.WHITE), line("Page ${page + 2} of $pages")))

        val yours = plugin.book().total(viewer.uniqueId)
        inventory.setItem(INFO, item(Material.BOOK, text("Bounty Board", NamedTextColor.WHITE),
            line("Wanted players: ${ranked.size}"),
            line("Total rewards: ${plugin.format(plugin.book().grandTotal())}"),
            line("On you: ${if (yours > 0) plugin.format(yours) else "nothing"}"),
            Component.empty(),
            line("/bounty set <player> <amount>")))
    }

    private fun head(wanted: BountyBook.Wanted, place: Int): ItemStack {
        val target = Bukkit.getOfflinePlayer(wanted.id)
        val newest = wanted.bounties.maxOf { it.placedAt }
        val item = ItemStack(Material.PLAYER_HEAD)
        item.editMeta(SkullMeta::class.java) { meta ->
            meta.setOwningPlayer(target)
            meta.displayName(plain(text("#$place ", NamedTextColor.DARK_GRAY).append(text(wanted.name, NamedTextColor.WHITE, TextDecoration.BOLD))))
            meta.lore(listOf(
                pair("Reward", plugin.format(wanted.total())),
                pair("Bounties", wanted.bounties.size.toString()),
                pair("Most from", wanted.biggestPlacer()),
                pair("Last placed", DATE.format(Instant.ofEpochMilli(newest))),
                Component.empty(),
                plain(if (target.isOnline) text("Online", NamedTextColor.GREEN) else text("Offline", NamedTextColor.DARK_GRAY))
            ))
        }
        return item
    }

    private fun pair(label: String, value: String) =
        plain(text("$label: ", NamedTextColor.GRAY).append(text(value, NamedTextColor.WHITE)))

    private fun line(value: String) = plain(text(value, NamedTextColor.GRAY))

    private fun item(material: Material, name: Component, vararg lore: Component): ItemStack {
        val item = ItemStack(material)
        item.editMeta { meta ->
            meta.displayName(plain(name))
            if (lore.isNotEmpty()) meta.lore(lore.toList())
        }
        return item
    }

    // item text is italic by default
    private fun plain(component: Component) = component.decoration(TextDecoration.ITALIC, false)
}

private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy").withZone(ZoneId.systemDefault())
