# MMS Tweaks

Downing, reviving and game over flow for MMSLive on Minecraft 26.3 (Fabric,
Java 25). It ties AbsolutRevive, You Were Slain, Third Person Death and
Cinematic Respawn into one sequence. Mods not built for 26.3 are expected to
run through `mms-uproot`.

Survival and progression changes (anvils, water currents, happy ghasts, copper
golems, stonecutters and recipes) live in `mms-gameplay`, which needs MMS Tweaks
0.2.6 or newer when both are installed.

## Flow

1. A player goes down. AbsolutRevive's HUD takes over and lists their options.
   Everyone sees "X is down!" in chat.
2. Downed players keep their hand items. With keepInventory off nobody can
   search them, and the HUD does not offer it.
3. Holding the self revive key (default R) for 3 seconds gets the player up,
   three times per life, with a quiet "Recovered" on screen (red on the
   third). Nothing says how many are left; a fourth attempt kills them
   ("succumbed to their wounds").
4. On death, every death screen (vanilla, You Were Slain, Third Person Death) is
   replaced by the game over screen: music ducks fast, a random jingle plays,
   and one of its five headlines shows over AbsolutRevive's death tint.
5. Clicking the death coordinates posts them to the player's own chat. The
   screen respawns after 15 seconds, or on Space, which fades the jingle out.
6. With Cinematic Respawn, the camera eases up past render distance behind the
   screen, with no black fade. Without it, the screen fades to black under the
   tint and text once the jingle's tail goes quiet.
7. After the respawn the text and tint fade out and the camera eases back down
   through Cinematic Respawn's wake-up shot. Holding Space skips each step.
8. While downed, the camera orbits the player in third person and eases back
   into their own view if they get up.

## Commands

Each command has a minimum tier: player, temp mod, moderator, admin or owner.
A player's tier is the higher of their op level and their Discord role, read
through the bot token and guild in `config/mms_tweaks/commands.json` and the
Discord Integration link file. Players with no link, or a Discord that cannot
be reached, fall back to the last cached tier, then to player.

- Player: `/enderchest` (`/ec`, `/echest`), `/workbench`, `/stonecutter`,
  `/grindstone`, `/trash`, `/afk`, `/rules`, `/suicide`, `/gametime`,
  `/death`, `/deathpos`, `/hat`.
- Temp mod: `/invsee`, `/near`, `/top`, `/deathpos <player>`, `/coords <player>`,
  `/lastpos <player>`.
- Moderator: `/fly`, `/flyspeed`, `/god`, `/heal`, `/feed`, `/repair`,
  `/extinguish`, `/rtp`, `/nick`, `/day`, `/night`, `/gm`, `/dimension`,
  `/enderchest <player>`, `/home`, `/home set`, `/home <player>`,
  `/deathpos tp`, `/smelt`, `/disenchant`, `/rename`, `/killitems`.
- Admin: `/rules reload`, `/mmstier`.

Teleporting is for staff only. `TeleportGate` runs after every mod has
registered its commands and raises `/home`, `/back`, `/bed`, `/spawn`, `/warp`,
`/tpa` and `/tpahere` to moderator, including the copies under
`/essentialcommands`. Players can still answer a staff request with `/tpaccept`
or `/tpdeny`.

## Chat

Chat is unsigned: the server sends player chat as system messages, ignores chat
sessions and does not enforce secure profiles. `:shortcode:` emoji expand as you
send, with a picker while you type one.

On the client:

- Every message has a timestamp. Repeats of the same message collapse into one
  with a counter.
- Player names get a head, in chat and in command suggestions.
- Chat and sent message history are kept in `logs/chatlog.json` across
  restarts, with a line marking each world or server you join.
- Ctrl+F or the button above the input searches chat. Right-click the button
  for case and regex settings.
- Right-clicking a message opens a menu to copy its text, time, counter, links
  or sender, to reply, or to delete it.
- New messages and the input bar slide in, and chat moves up to clear extra
  heart rows and the armor bar.
- A drunk player's messages are scrambled for everyone, and a drunk reader sees
  all chat scrambled.
- Joining a server that runs MMS Tweaks says that chat reports are disabled.
- The button at the bottom right of the chat screen shows whether messages can
  be reported, and picks the signing mode for the server. By default messages
  are signed only when a server demands it.
- Reporting is turned off in the social interactions screen on servers where
  messages cannot be reported.
- The settings are in `config/mms_tweaks/chat.json`.

MMS Tweaks replaces Chat Patches, Chat Animation, Chat Heads, No Chat Reports
and Styled Player List, and does not load alongside them.

## Player list

The player list shows a title, the player count, TPS and your ping. Ping is
measured and sent every second. In singleplayer the list also shows when you are
alone.

- `/plstyle <style>` or `/styledplayerlist switch <style>` picks your own style.
  `default` and `animated` are built in.
- `/styledplayerlist switchothers <targets> <style>` sets it for others, and
  `/styledplayerlist reload` rereads the config.

`config/mms_tweaks/playerlist.json` holds the title, the default style and the
styles. Lines take `&` color codes, `&#RRGGBB` and these tokens: `{title}`,
`{rainbow}`, `{online}`, `{max}`, `{tps}`, `{ping}`, `{health}`, `{playtime}`,
`{time}` and `{world}`.

## World

Clay falls like sand when nothing holds it up.

## Build

```bash
./gradlew build
```

`libs/` (gitignored) needs `absolutrevive-1.2.2+26.3.jar` (built from
`../absolutrevive-26.3`), `perspective_api-1.5.0-beta+fabric-26.2.jar`,
`xaerominimap-fabric-26.3-26.6.2.jar` and
`BrewinAndChewin-Fly-4.5.5-fly+26.3.jar` for compiling.
