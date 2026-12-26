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

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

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
                            .replace("hu/qliqs/WsClient", Type.getInternalName(Socket.class))
                            .replace("net/minecraft/server/MinecraftServer", Type.getInternalName(Socket.class))
                            .replace("org/java_websocket/exceptions/WebsocketNotConnectedException", "java/lang/IllegalStateException")
                            .replace("net/minecraft/server/level/ServerPlayer", "java/net/HttpURLConnection");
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
