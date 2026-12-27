package dev.aika.smsn.patch;

import com.google.gson.JsonParser;
import dev.aika.smsn.SMSN;
import dev.aika.smsn.config.SMSNConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;

class RuleBehaviorTest {
    private final SMSNConfig previous = SMSN.CONFIG;

    @BeforeEach
    void defaults() {
        SMSN.CONFIG = new SMSNConfig();
    }

    @AfterEach
    void restore() {
        SMSN.CONFIG = previous;
    }

    // Substitute fixture types only. Exercise the actual packaged selectors, conditions and actions.
    private static Patch rule(String id, String target) throws IOException {
        var stream = RuleBehaviorTest.class.getResourceAsStream("/META-INF/smsn/patches.json");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(reader).getAsJsonArray()) {
                var json = entry.getAsJsonObject();
                if (!id.equals(json.get("modId").getAsString() + ":" + json.get("id").getAsString())) continue;
                var variants = new ArrayList<Variant>();
                for (var candidate : json.getAsJsonArray("variants")) {
                    var spec = candidate.getAsJsonObject();
                    if (!spec.getAsJsonObject("targets").has(target)) continue;
                    var mapped = spec.toString()
                            .replace("Lcom/stereowalker/unionlib/supporter/Cosmetic;", "Ljava/lang/Object;")
                            .replace("hu/qliqs/WsClient", Type.getInternalName(Socket.class))
                            .replace("net/minecraft/server/MinecraftServer", Type.getInternalName(Socket.class))
                            .replace("org/java_websocket/exceptions/WebsocketNotConnectedException", "java/lang/IllegalStateException")
                            .replace("net/minecraft/server/level/ServerPlayer", "java/net/HttpURLConnection")
                            .replace("org/zeith/hammerlib/util/java/net/HttpRequest", Type.getInternalName(FakeHttpRequest.class))
                            .replace("org/zeith/hammerlib/util/shaded/json/JSONTokener", Type.getInternalName(Tokener.class))
                            .replace("com/mojang/authlib/minecraft/MinecraftProfileTexture$Type", "java/lang/Thread$State")
                            .replace("com/mojang/authlib/GameProfile", "java/lang/String");
                    variants.add(Variant.parse(JsonParser.parseString(mapped).getAsJsonObject()));
                }
                assertFalse(variants.isEmpty(), "Missing target " + target);
                return new Patch(id, variants, Patch.Requirement.forTargets(
                        json.has("optional") && json.get("optional").getAsBoolean(), 1));
            }
        }
        throw new AssertionError("Missing packaged patch " + id);
    }

    private static Class<?> apply(Class<?> fixture, Patch... patches) throws IOException {
        var node = readClass(fixture, ClassReader.EXPAND_FRAMES);
        var results = PatchEngine.apply(node, List.of(patches));
        for (var patch : patches) assertEquals(PatchStatus.APPLIED, results.get(patch.id()), patch.id());
        return define(fixture, node);
    }

    private static Class<?> define(Class<?> fixture, ClassNode node) {
        var writer = new ClassWriter(0);
        node.accept(writer);
        var bytes = writer.toByteArray();
        // The constructor bridge references its own class by name, so use a named class here.
        return new ClassLoader(fixture.getClassLoader()) {
            Class<?> define() {
                return defineClass(fixture.getName(), bytes, 0, bytes.length);
            }
        }.define();
    }

    public static class Donors {
        public CompletableFuture<List<String>> donators;

        public void start() {
            donators = CompletableFuture.completedFuture(List.of("online"));
        }

        public boolean isDonator(String id) {
            return donators.join().contains(id);
        }
    }

    public static class LegacyDonors {
        public static List<String> donators = new ArrayList<>();

        public static void start() {
            donators.add("online");
        }
    }

    @Test
    void voidscapePreservesBothDonorLayouts() throws Exception {
        var patch = rule("voidscape:donator", "tamaized.voidscape.network.DonatorHandler");
        var legacy = apply(LegacyDonors.class, patch);
        var type = apply(Donors.class, patch);
        for (boolean enabled : new boolean[]{false, true}) {
            SMSN.CONFIG.voidscapeDonator = enabled;
            legacy.getMethod("start").invoke(null);
            assertEquals(enabled ? List.of("online") : List.of(), legacy.getField("donators").get(null));
            var obj = type.getConstructor().newInstance();
            type.getMethod("start").invoke(obj);
            assertTrue(((CompletableFuture<?>) type.getField("donators").get(obj)).isDone());
            assertEquals(enabled, type.getMethod("isDonator", String.class).invoke(obj, "online"));
        }
    }

    public static class Supporters {
        public Map<String, String> patrons;

        public Map<String, String> query() {
            throw new AssertionError("Unexpected request");
        }

        public void refresh() {
            patrons.put("tier", "new");
        }
    }

    @Test
    void exposureRefreshCanWriteThroughTheCachedMap() throws Exception {
        var type = apply(Supporters.class, rule("exposure:patreon", "io.github.mortuusars.exposure.util.supporter.Patreon"));
        var obj = type.getConstructor().newInstance();
        var result = type.getMethod("query").invoke(obj);
        assertEquals(Map.of(), result);
        type.getMethod("refresh").invoke(obj);
        assertEquals(Map.of("tier", "new"), result);
    }

    public static class Cosmetics {
        public static final Object NONE = new Object();
        public static Map<String, Object> ALL_COSMETICS = Map.of();
        public static int calls;

        public static void obtainAllCosmetics(File root, File cache, File assets, boolean async) {
            calls++;
            if (async) CompletableFuture.runAsync(() -> {}).whenComplete((result, error) -> {}).join();
        }
    }

    @Test
    void unionLibSeedsOnlyAnEmptyCacheWhenCosmeticsAreDisabled() throws Exception {
        var patch = rule("unionlib:obtain_all_cosmetics", "com.stereowalker.unionlib.supporter.Cosmetics");
        var type = apply(Cosmetics.class, patch);
        var obtain = type.getMethod("obtainAllCosmetics", File.class, File.class, File.class, boolean.class);
        var cache = type.getField("ALL_COSMETICS");
        var calls = type.getField("calls");
        obtain.invoke(null, null, null, null, false);
        assertEquals(1, calls.getInt(null));
        assertEquals(Map.of(), cache.get(null));

        SMSN.CONFIG.unionLibCosmeticsFeature = false;
        obtain.invoke(null, null, null, null, false);
        assertEquals(Map.of("", type.getField("NONE").get(null)), cache.get(null));
        var saved = Map.of("saved", new Object());
        cache.set(null, saved);
        obtain.invoke(null, null, null, null, false);
        assertSame(saved, cache.get(null));
        assertEquals(1, calls.getInt(null));
    }

    @Test
    void unionLibRejectsCosmeticsSignatureCallAndFieldDrift() throws Exception {
        var patch = rule("unionlib:obtain_all_cosmetics", "com.stereowalker.unionlib.supporter.Cosmetics");
        for (String change : List.of("descriptor", "static", "runAsync", "whenComplete", "ALL_COSMETICS", "NONE")) {
            var node = readClass(Cosmetics.class, 0);
            var method = patch.select(node).method();
            switch (change) {
                case "descriptor" -> method.desc = "(Ljava/io/File;Z)V";
                case "static" -> method.access &= ~ACC_STATIC;
                case "runAsync", "whenComplete" -> {
                    for (var insn : method.instructions) {
                        if (insn instanceof MethodInsnNode call && call.name.equals(change)) call.name = "other";
                    }
                }
                case "ALL_COSMETICS", "NONE" -> {
                    var field = node.fields.stream().filter(f -> f.name.equals(change)).findFirst().orElseThrow();
                    if (change.equals("ALL_COSMETICS")) field.access &= ~ACC_STATIC;
                    else field.desc = "Ljava/lang/String;";
                }
            }
            var before = method.instructions.toArray();
            assertEquals(PatchStatus.UNMATCHED, PatchEngine.apply(node, List.of(patch)).get(patch.id()), change);
            assertArrayEquals(before, method.instructions.toArray(), change);
        }
    }

    public static class RepostWarning {
        public static void lambda$register$8(Path path) throws IOException {
            Files.writeString(path, "marker", StandardCharsets.UTF_8);
        }
    }

    public static class UnrelatedListener {
        public static void lambda$register$8(Path path) throws IOException {
            Files.writeString(path, "other");
        }
    }

    @Test
    void additionalStructuresRequiresTheExactMarkerWrite() throws Exception {
        var patch = rule("additionalstructures:stop_mod_reposts_messages", "xxrexraptorxx.additionalstructures.Events");
        apply(RepostWarning.class, patch);
        var unrelated = readClass(UnrelatedListener.class, 0);
        assertEquals(PatchStatus.UNMATCHED, PatchEngine.apply(unrelated, List.of(patch)).get(patch.id()));
    }

    // Use one class so that the transformed tick receives the actual transformed client.
    public static class Socket {
        public boolean initialized, connected;
        public int sends, ticks, disconnected;

        public Socket(URI uri) {
            connect();
            initialized = true;
        }

        public void connect() {
            connected = true;
        }

        public void send(String message) {
            if (!connected) throw new IllegalStateException();
            sends++;
        }

        public static void onWorldTick(Socket client) {
            if ((client.ticks + 1) % 20 == 0) {
                try {
                    client.send("time");
                } catch (IllegalStateException disconnected) {
                    client.disconnected++;
                }
            }
            client.ticks++;
        }
    }

    public static class Tram {
        public static void playSound(String text, String voice, HttpURLConnection[] connections) throws IOException {
            connections[0].getInputStream();
        }
    }

    @Test
    void tramNeverLosesATickWithEitherPatchDisabledOrAfterToggling() throws Exception {
        var connect = rule("tram_additions:tts_connect", "hu.qliqs.WsClient");
        var send = rule("tram_additions:tts_send", "hu.qliqs.WorldTick");
        for (var patches : List.of(List.of(connect, send), List.of(connect), List.of(send))) {
            var socket = apply(Socket.class, patches.toArray(Patch[]::new));
            var tick = socket.getMethod("onWorldTick", socket);
            for (boolean enabled : new boolean[]{false, true}) {
                SMSN.CONFIG.createTramAdditionsTTS = enabled;
                var client = socket.getConstructor(URI.class).newInstance(URI.create("ws://example.invalid"));
                assertTrue(socket.getField("initialized").getBoolean(client));
                boolean connected = enabled || !patches.contains(connect);
                assertEquals(connected, socket.getField("connected").getBoolean(client));
                int attempts = 0, ticks = 0;
                for (boolean active : new boolean[]{enabled, !enabled, enabled}) {
                    SMSN.CONFIG.createTramAdditionsTTS = active;
                    for (int i = 0; i < 20; i++) tick.invoke(null, client);
                    if (active || !patches.contains(send)) attempts++;
                    ticks += 20;
                    assertEquals(ticks, socket.getField("ticks").getInt(client));
                    assertEquals(connected ? attempts : 0, socket.getField("sends").getInt(client));
                    assertEquals(connected ? 0 : attempts, socket.getField("disconnected").getInt(client));
                }
            }
        }
    }

    @Test
    void tramBlocksSpeechTextEvenWhenTheSocketIsNotUsed() throws Exception {
        var play = apply(Tram.class, rule("tram_additions:tts_request", "hu.qliqs.Utils"))
                .getMethod("playSound", String.class, String.class, HttpURLConnection[].class);
        for (boolean enabled : new boolean[]{false, true, false}) {
            SMSN.CONFIG.createTramAdditionsTTS = enabled;
            int[] requests = {0};
            var fake = new HttpURLConnection(null) {
                public void connect() {}
                public void disconnect() {}
                public boolean usingProxy() { return false; }
                public java.io.InputStream getInputStream() { requests[0]++; return java.io.InputStream.nullInputStream(); }
            };
            play.invoke(null, "test", "en", new HttpURLConnection[]{fake});
            assertEquals(enabled ? 1 : 0, requests[0]);
        }
    }

    public static class FakeHttpRequest {
        public static int requests;

        public static FakeHttpRequest get(CharSequence url) {
            requests++;
            return new FakeHttpRequest();
        }

        public static FakeHttpRequest head(CharSequence url) { return get(url); }
        public FakeHttpRequest userAgent(String name) { return this; }
        public String body() { return "remote"; }
    }

    public record Tokener(String body) {
        public Optional<List<String>> nextValueARR() { return Optional.of(List.of(body)); }
    }

    public static class RepostSites {
        public static final List<String> ILLEGAL_SITES;

        static {
            List<String> sites = List.of();
            try {
                sites = new Tokener(FakeHttpRequest.get("sites").userAgent("test").body())
                        .nextValueARR().stream().flatMap(List::stream).toList();
            } catch (Throwable error) {
                error.printStackTrace();
            }
            ILLEGAL_SITES = sites;
        }
    }

    @Test
    void hammerLibStaticRefreshKeepsTheOriginalFinalAssignment() throws Exception {
        var patch = rule("hammerlib:repost_sites", "org.zeith.hammerlib.core.adapter.ModSourceAdapter");
        for (int flags : FRAME_FLAGS) {
            for (boolean enabled : new boolean[]{false, true}) {
                FakeHttpRequest.requests = 0;
                SMSN.CONFIG.hammerLibOnlineChecks = enabled;
                var node = readClass(RepostSites.class, flags);
                assertEquals(PatchStatus.APPLIED, PatchEngine.apply(node, List.of(patch)).get(patch.id()));
                var sites = define(RepostSites.class, node).getField("ILLEGAL_SITES");
                assertTrue(Modifier.isFinal(sites.getModifiers()));
                assertEquals(enabled ? List.of("remote") : List.of(), sites.get(null));
                assertEquals(enabled ? 1 : 0, FakeHttpRequest.requests);
            }
        }
    }

    @Test
    void hammerLibRejectsChangedInitializersWithoutPartialRewrites() throws Exception {
        var patch = rule("hammerlib:repost_sites", "org.zeith.hammerlib.core.adapter.ModSourceAdapter");
        for (String change : List.of("before", "inside", "after", "registration", "handler", "finally", "call", "field")) {
            var node = readClass(RepostSites.class, ClassReader.EXPAND_FRAMES);
            var method = patch.select(node).method();
            var code = method.instructions;
            var block = method.tryCatchBlocks.get(0);
            switch (change) {
                case "before", "inside", "after" -> {
                    node.fields.add(new FieldNode(ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "extra", "I", null, null));
                    var write = new InsnList();
                    write.add(new InsnNode(ICONST_5));
                    write.add(new FieldInsnNode(PUTSTATIC, node.name, "extra", "I"));
                    if (change.equals("before")) code.insert(write);
                    else if (change.equals("inside")) code.insert(block.start, write);
                    else {
                        for (var insn : code) if (insn.getOpcode() == RETURN) code.insertBefore(insn, write);
                    }
                }
                case "registration" -> code.insert(block.start,
                        new MethodInsnNode(INVOKESTATIC, node.name, "register", "()V", false));
                case "handler" -> method.tryCatchBlocks.clear();
                case "finally" -> block.type = null;
                case "call" -> {
                    for (var insn : code) {
                        if (insn instanceof MethodInsnNode call && call.name.equals("get")) call.name = "head";
                    }
                }
                case "field" -> node.fields.get(0).desc = "Ljava/util/Collection;";
            }
            var before = code.toArray();
            var status = PatchEngine.apply(node, List.of(patch)).get(patch.id());
            boolean unmatched = change.equals("call") || change.equals("field");
            assertEquals(unmatched ? PatchStatus.UNMATCHED : PatchStatus.SKIPPED, status, change);
            assertArrayEquals(before, code.toArray(), change);
            if (!unmatched) assertThrows(IllegalArgumentException.class,
                    () -> PatchEngine.applyChecked(node, List.of(patch), (p, match) -> {}), change);
            if (change.equals("before") || change.equals("inside") || change.equals("after")) {
                var type = define(RepostSites.class, node);
                assertEquals(5, type.getField("extra").get(null));
                assertEquals(List.of("remote"), type.getField("ILLEGAL_SITES").get(null));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> variants("unsafe", """
                {"match":{"method":"<clinit>","desc":"()V","static":true},"action":"RETURN_VOID"}
                """));
    }

    public static class EmissiveSkins {
        public static String adaptGameProfileToEmissiveTextures(String name) {
            FakeHttpRequest.head(name);
            return FakeHttpRequest.get(name).body();
        }

        public static EnumSet<Thread.State> findEmissiveTextureTypes(String id) {
            if (FakeHttpRequest.get(id) == null) return EnumSet.noneOf(Thread.State.class);
            return EnumSet.of(Thread.State.NEW);
        }
    }

    @Test
    void hammerLibEmissiveRulesHandleSignatureAndCallSiteChangesIndependently() throws Exception {
        String target = "org.zeith.hammerlib.client.render.entity.player.EmissiveSkinHelper";
        var profile = rule("hammerlib:emissive_profile", target);
        var types = rule("hammerlib:emissive_types", target);
        var type = apply(EmissiveSkins.class, profile, types);
        var adapt = type.getMethod("adaptGameProfileToEmissiveTextures", String.class);
        var find = type.getMethod("findEmissiveTextureTypes", String.class);
        for (boolean enabled : new boolean[]{false, true, false}) {
            FakeHttpRequest.requests = 0;
            SMSN.CONFIG.hammerLibEmissiveSkins = enabled;
            assertEquals(enabled ? "remote" : "local", adapt.invoke(null, "local"));
            assertEquals(enabled ? EnumSet.of(Thread.State.NEW) : EnumSet.noneOf(Thread.State.class), find.invoke(null, "id"));
            assertEquals(enabled ? 3 : 0, FakeHttpRequest.requests);
        }
        for (String change : List.of("descriptor", "static", "call")) {
            var node = readClass(EmissiveSkins.class, 0);
            var method = profile.select(node).method();
            if (change.equals("descriptor")) method.desc = "(Ljava/lang/String;)Ljava/lang/Object;";
            else if (change.equals("static")) method.access &= ~ACC_STATIC;
            else for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.equals("head")) call.name = "get";
            }
            var before = method.instructions.toArray();
            var status = PatchEngine.apply(node, List.of(profile, types));
            assertEquals(PatchStatus.UNMATCHED, status.get(profile.id()), change);
            assertArrayEquals(before, method.instructions.toArray());
            assertEquals(PatchStatus.APPLIED, status.get(types.id()));
        }
    }

    public static class LinkStorage {
        public static void lambda$new$1(List<String> urls, Consumer<String> consumer) {
            for (String url : urls) {
                FakeHttpRequest.get(url);
                consumer.accept("remote");
            }
        }
    }

    @Test
    void hammerLibLinkRepositoryRespectsOnlineChecksSwitch() throws Exception {
        var patch = rule("hammerlib:link_repository", "org.zeith.hammerlib.util.ZeithLinkRepository$Storage$1");
        var type = apply(LinkStorage.class, patch);
        var fetch = type.getMethod("lambda$new$1", List.class, Consumer.class);
        for (boolean enabled : new boolean[]{false, true, false}) {
            FakeHttpRequest.requests = 0;
            var received = new ArrayList<String>();
            SMSN.CONFIG.hammerLibOnlineChecks = enabled;
            fetch.invoke(null, List.of("https://example.invalid/links.json"), (Consumer<String>) received::add);
            assertEquals(enabled ? 1 : 0, FakeHttpRequest.requests);
            assertEquals(enabled ? List.of("remote") : List.of(), received);
        }
    }

    @Test
    void constructorsCannotReturnEarlyOrSkipInitialization() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> variants("unsafe", """
                {"match":{"method":"<init>","desc":"()V"},"action":"RETURN_VOID"}
                """));
        var unsafe = variants("unsafe", """
                {"match":{"method":"<init>","desc":"(Ljava/net/URI;)V"},"action":"SKIP_INVOKE",
                 "at":{"type":"INVOKE","owner":"java/lang/Object","name":"<init>","desc":"()V"}}
                """);
        assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(readClass(Socket.class, 0), List.of(unsafe)).get("unsafe"));
    }
}
