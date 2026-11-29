# FamilyFriendly30

A relentlessly wholesome, family-friendly streamer NPC for Minecraft... who randomly snaps into menace mode.
He chats using a small AI model that runs on your own PC. No internet or account needed.

**Minecraft Java 26.3 · Fabric · one file, everything included**

## Install (once)

1. Install **Fabric Loader** for Minecraft **26.3**: download the installer from https://fabricmc.net/use/installer/, run it, pick 26.3, and click Install.
2. Put `familyfriendly30-1.0.0.jar` into your `mods` folder:
   - Windows: press Win+R, type `%appdata%\.minecraft\mods`, press Enter (create the `mods` folder if it doesn't exist)
   - Mac: `~/Library/Application Support/minecraft/mods`
3. In the Minecraft Launcher, pick the **fabric-loader-26.3** profile and play.

You don't need Fabric API or anything else. It's all inside the one file.

## Play

- Open a world and type **`/ff30`** to summon him. Typing it again calls him back to you.
- Talk to him in normal chat when you're near him (within ~16 blocks), or say "ff30" in your message.
- The first time you open a world, his brain takes about 10–30 seconds to unpack. After that it's quick.

### Commands (type in chat)

| Say | What he does |
|---|---|
| "follow me" / `!follow` | Follows you (teleports to catch up) |
| "stay" / "wait here" / `!stay` | Stands still |
| "go play" / `!roam` | Wanders around |
| "protect me" / `!protect` | Follows and guards you |
| "kill that zombie" / `!attack` | Attacks the mob you name (or the nearest hostile one) |
| "pick up the loot" / `!loot` | Collects nearby drops and brings them to you |
| "rate this" / `!rate` | Gives a rating out of 10 (it's always 9.5) |
| `!snap` or `/ff30 snap` | Menace mode, right now |
| `/ff30 remove` | Sends him home |

### What to expect

- **Wholesome mode:** follows you, fights hostile mobs, brings you loot, gives you flowers and cookies, and talks to his imaginary stream chat.
- **Menace mode** (randomly every 1.5–4 minutes, lasting 30–90 seconds): he freezes, then snaps. Fake explosions, lightning, launching animals, overkill on every mob, and a celebration after each kill. **It never breaks blocks or hurts players, villagers, golems or pets.**
- **Swear jar:** swear in chat near him and you'll get punished (launched into the sky with slow falling, a lightning "warning shot", an emerald for the jar, or a timeout).
- Hitting him doesn't hurt him. It just makes him snap.

## Multiplayer

The same file works on servers and LAN worlds. Everyone who joins needs the mod installed, but only the host/server runs the AI.
A dedicated server needs about 2 GB of spare memory for the AI. Realms doesn't support mods.

## Credits

AI model: Qwen2.5-1.5B-Instruct (Apache 2.0). AI runtime: java-llama.cpp / llama.cpp (MIT). See `LICENSE-MODEL.txt`.
