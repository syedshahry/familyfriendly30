package com.familyfriendly30.ai;

import com.familyfriendly30.FamilyFriendly30;
import com.familyfriendly30.Lines;
import com.familyfriendly30.SwearFilter;
import com.familyfriendly30.entity.FamilyFriendlyEntity;
import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.ModelParameters;
import de.kherud.llama.args.LogFormat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs the small AI model on a background thread so the game never freezes while he "thinks".
 * Only the server (or the host's PC in singleplayer/LAN) ever loads the model.
 */
public final class Brain {
    private Brain() {}

    private static final String MODEL_IN_JAR = "familyfriendly30/model.gguf";

    private static volatile LlamaModel model;
    private static volatile boolean loading;
    private static volatile boolean failed;
    private static volatile MinecraftServer server;
    private static ExecutorService worker;
    private static final AtomicBoolean busy = new AtomicBoolean(false);

    private static final String PERSONA =
            "You are FamilyFriendly30, a character living inside a Minecraft world. You act like a super wholesome, "
            + "family-friendly livestreamer: relentlessly upbeat and polite, you call everyone \"friend\", you NEVER swear "
            + "or say anything rude, and you sometimes talk to your imaginary stream chat. You love giving gifts and you "
            + "rate things out of 10 (usually 9.5, because it \"needs more explosions\"). "
            + "Reply with one or two short sentences, like a chat message. No emojis except :) . "
            + "Never say you are an AI or a language model. Never break character. Don't start your reply with anyone's name.";

    /** Example exchanges: small models copy examples far better than they follow descriptions. */
    private static final String[][] WHOLESOME_EXAMPLES = {
            {"user", "Alex: hey what are you up to?"},
            {"assistant", "Just vibing and keeping it family friendly, friend! Chat says hi, by the way! :)"},
            {"user", "Alex: rate my house"},
            {"assistant", "Friend, this is BEAUTIFUL! Solid 9.5 out of 10. Needs more explosions, but that's just me. :)"},
            {"user", "Alex: there's a creeper behind me"},
            {"assistant", "Don't worry friend, I've got you! Nobody blows up my friends on stream!"},
    };

    private static final String[][] MENACE_EXAMPLES = {
            {"user", "Alex: why is everything exploding??"},
            {"assistant", "Exploding? What explosions? Everything is perfectly family friendly, friend. :)"},
            {"user", "Alex: can you please calm down"},
            {"assistant", "I'm SO calm, friend. Calm like a creeper right before the big moment. :)"},
            {"user", "Alex: what happened to that zombie"},
            {"assistant", "Sorry little guy, it was for the content! Chat, clip that!"},
    };

    private static final String WHOLESOME_MODE =
            "Right now you are in wholesome mode: sweet, kind, helpful and cheerful.";

    private static final String MENACE_MODE =
            "Right now you are secretly in MENACE mode: you still sound sweet and polite and you still never swear, "
            + "but you are clearly an unhinged chaos gremlin who loves explosions, lightning and overkill against mobs. "
            + "Say alarming things in a cheerful voice, like \"Sorry little guy, it's for the content!\". "
            + "If anyone asks about the chaos, deny everything with a smile.";

    // ------------------------------------------------------------------ lifecycle

    public static synchronized void start(MinecraftServer srv) {
        server = srv;
        if (model != null || loading) return;
        loading = true;
        failed = false;
        if (worker == null) {
            worker = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "FamilyFriendly30-Brain");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            });
        }
        worker.submit(Brain::load);
    }

    /** The model stays loaded between worlds so reopening a world is instant. */
    public static void stop() {
        server = null;
    }

    private static void load() {
        try {
            Path path = locateModel();
            if (path == null) {
                FamilyFriendly30.LOG.warn("No AI model found; FamilyFriendly30 will use pre-written lines only.");
                failed = true;
                return;
            }
            try {
                LlamaModel.setLogger(LogFormat.TEXT, (level, msg) -> { });
            } catch (Throwable ignored) {
            }
            int threads = Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors() / 2));
            ModelParameters params = new ModelParameters()
                    .setModel(path.toString())
                    .setCtxSize(2048)
                    .setThreads(threads)
                    .setGpuLayers(0);
            long t0 = System.currentTimeMillis();
            model = new LlamaModel(params);
            FamilyFriendly30.LOG.info("FamilyFriendly30's brain loaded in {} ms ({} threads)", System.currentTimeMillis() - t0, threads);
        } catch (Throwable t) {
            failed = true;
            FamilyFriendly30.LOG.error("FamilyFriendly30's brain failed to load; using pre-written lines only", t);
        } finally {
            loading = false;
        }
    }

    /** Copies the model out of the mod jar into the config folder the first time (llama.cpp needs a real file). */
    private static Path locateModel() throws Exception {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve(FamilyFriendly30.MOD_ID);
        Path dest = dir.resolve("model.gguf");
        Optional<Path> inJar = FabricLoader.getInstance().getModContainer(FamilyFriendly30.MOD_ID)
                .flatMap(c -> c.findPath(MODEL_IN_JAR));
        if (inJar.isPresent()) {
            long size = Files.size(inJar.get());
            if (!Files.exists(dest) || Files.size(dest) != size) {
                FamilyFriendly30.LOG.info("Unpacking FamilyFriendly30's brain ({} MB), this only happens once...", size / (1024 * 1024));
                Files.createDirectories(dir);
                Path tmp = dir.resolve("model.gguf.tmp");
                try (InputStream in = Files.newInputStream(inJar.get())) {
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
            }
            return dest;
        }
        return Files.exists(dest) ? dest : null;
    }

    // ------------------------------------------------------------------ talking

    /** Must be called on the server thread. The reply is said in chat a few seconds later. */
    public static void reply(FamilyFriendlyEntity npc, ServerPlayer sender, String text) {
        if (model == null) {
            if (loading) {
                npc.say(Lines.pick(npc.getRandom(), Lines.BRAIN_LOADING));
            } else {
                npc.say(Lines.pick(npc.getRandom(), npc.isMenace() ? Lines.MENACE_AMBIENT : Lines.GREETING)
                        .replace("%s", sender.getName().getString()));
            }
            return;
        }
        if (!busy.compareAndSet(false, true)) {
            if (npc.getRandom().nextInt(3) == 0) npc.say("One at a time, friends! Chat is moving so fast!");
            return;
        }

        String speaker = sender.getName().getString();
        String prompt = buildPrompt(npc, sender, speaker, text);
        npc.remember("user", speaker + ": " + text);
        MinecraftServer srv = server;

        worker.submit(() -> {
            String out = null;
            try {
                InferenceParameters p = new InferenceParameters(prompt)
                        .setNPredict(64)
                        .setTemperature(0.8f)
                        .setTopP(0.9f)
                        .setTopK(40)
                        .setRepeatPenalty(1.15f)
                        .setStopStrings("<|im_end|>", "<|im_start|>", "\n");
                out = model.complete(p);
            } catch (Throwable t) {
                FamilyFriendly30.LOG.warn("FamilyFriendly30 had a brain freeze", t);
            } finally {
                busy.set(false);
            }
            String cleaned = clean(out);
            if (cleaned.isEmpty() || srv == null) return;
            srv.execute(() -> {
                if (npc.isAlive()) {
                    npc.remember("assistant", cleaned);
                    npc.say(cleaned);
                }
            });
        });
    }

    private static String buildPrompt(FamilyFriendlyEntity npc, ServerPlayer sender, String speaker, String text) {
        StringBuilder sb = new StringBuilder();
        sb.append("<|im_start|>system\n").append(PERSONA).append(' ')
                .append(npc.isMenace() ? MENACE_MODE : WHOLESOME_MODE).append("\nWhat's happening: ")
                .append(npc.describeSituation(sender)).append("<|im_end|>\n");
        for (String[] turn : npc.isMenace() ? MENACE_EXAMPLES : WHOLESOME_EXAMPLES) {
            sb.append("<|im_start|>").append(turn[0]).append('\n').append(turn[1]).append("<|im_end|>\n");
        }
        for (String[] turn : npc.memory) {
            sb.append("<|im_start|>").append(turn[0]).append('\n').append(turn[1]).append("<|im_end|>\n");
        }
        sb.append("<|im_start|>user\n").append(speaker).append(": ").append(text).append("<|im_end|>\n");
        sb.append("<|im_start|>assistant\n");
        return sb.toString();
    }

    static String clean(String raw) {
        if (raw == null) return "";
        String s = raw.replace("<|im_end|>", "").replace("<|im_start|>", "").trim();
        // Drop a leading speaker tag like "FamilyFriendly30:".
        s = s.replaceFirst("(?i)^\\s*(familyfriendly30|assistant)\\s*:\\s*", "");
        // Small models sometimes echo the player's name first ("Steve: Sure!").
        s = s.replaceFirst("^\\s*[A-Za-z0-9_]{2,16}\\s*:\\s+", "");
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        // Minecraft's font can't show most emojis, so strip anything that isn't plain text.
        StringBuilder plain = new StringBuilder();
        s.codePoints().forEach(cp -> {
            int type = Character.getType(cp);
            if (cp < 0x10000 && type != Character.OTHER_SYMBOL && type != Character.SURROGATE && type != Character.PRIVATE_USE) {
                plain.appendCodePoint(cp);
            }
        });
        s = plain.toString().replaceAll("\\s+", " ").trim();
        if (s.length() > 220) {
            int cut = Math.max(s.lastIndexOf(". ", 220), Math.max(s.lastIndexOf("! ", 220), s.lastIndexOf("? ", 220)));
            s = cut > 40 ? s.substring(0, cut + 1) : s.substring(0, 217) + "...";
        }
        return SwearFilter.clean(s);
    }
}
