<img src="images/banner.png" alt="Player Bounties: put a price on any player's head">

# Player Bounties

A Minecraft Java plugin for Paper servers. Players put money on each other's heads, and whoever gets the kill gets paid.

Players don't need to install anything.

## What it does

**Placing bounties**

- `/bounty set <player> <amount>` takes the money from you and puts it on their head
- Amounts like `500`, `2.5k` or `1m` all work
- Bounties stack, so lots of players can add to the same target
- Works on offline players too, if the server allows it

**Claiming them**

- Kill a wanted player and the whole reward is paid to you
- The server hears about it, and you get a sound
- You can't claim bounties you placed yourself
- No reward if the killer and the target are on the same connection, so alts can't farm it

**Bounty board (`/bounty`)**

- A head for every wanted player, highest reward first
- Hover a head to see the reward, how many bounties, who put up the most and when the last one was placed
- Shows if they're online, and how much is on you
- 45 players on each page

<img src="images/bounty-board.png" alt="The bounty board with a head for each wanted player">

**Messages**

<img src="images/chat.png" alt="Chat messages for placing, warning and claiming bounties">

These pictures are drawn previews with made-up players, so it may look slightly different in the game.

Bounties are saved, so they're still there after a restart. Wanted players get a reminder when they join.

## Installing

You need a [Paper](https://papermc.io) 26.3 server with Java 25, plus [Vault](https://www.spigotmc.org/resources/vault.34315/) and an economy plugin. [Player Economy](https://github.com/xCh4rL0ttEx/Player-Economy) is made to go with it, but any Vault economy works.

1. Download the `.jar` from [Releases](https://github.com/xCh4rL0ttEx/Player-Bounties/releases)
2. Put it in your server's `plugins` folder, next to Vault and your economy plugin
3. Restart the server
4. Edit `plugins/PlayerBounties/config.yml`, then run `/bounty reload`

## Commands

| Command | What it does | Who can use it |
|---|---|---|
| `/bounty` | Opens the bounty board | Everyone |
| `/bounty set <player> <amount>` | Puts a bounty on a player | Everyone |
| `/bounty check [player]` | Shows the bounty on a player, or on you | Everyone |
| `/bounty top` | The 10 most wanted, in chat | Everyone |
| `/bounty remove <player>` | Takes all bounties off a player and refunds them | Operators |
| `/bounty reload` | Reloads the config | Operators |

## Permissions

| Permission | What it's for | Default |
|---|---|---|
| `bounties.use` | Open the board and check bounties | Everyone |
| `bounties.set` | Put bounties on players | Everyone |
| `bounties.claim` | Get paid for killing a wanted player | Everyone |
| `bounties.exempt` | Nobody can put a bounty on you | Nobody |
| `bounties.nocooldown` | Skip the wait between bounties | Operators |
| `bounties.admin` | Use `/bounty remove` and `/bounty reload` | Operators |

## Config

Everything is in `config.yml`: the lowest and highest bounty, the cooldown, offline targets, the same connection check, refunds, broadcasts, the claim sound, the join reminder, the menu title and every message. Messages use colours like `<gray>`, `<white>` or `<#9ca3af>`.

## Building it

You need Java 25.

```
./gradlew build
```

The `.jar` will be in `build/libs`. GitHub also builds it after every change, and you can download it from the Actions tab.

## Good to know

- Exempt players can only be checked while they're online, so an offline player with `bounties.exempt` can still get a bounty
- Money uses whatever currency your economy plugin is set to

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
