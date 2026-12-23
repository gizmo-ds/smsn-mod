package dev.aika.smsn.patch;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class ReturnAndFieldPatchTest {
    private static Patch store(String method, String field, String value) {
        return variants(method, """
                {"match":{"method":"%s"},"action":{"type":"RETURN_VALUE","storeField":"%s","value":%s}}
                """.formatted(method, field, value));
    }

    @Test
    void earlyReturnsVerifyWithCompressedAndExpandedFrames() throws Exception {
        for (int flags : FRAME_FLAGS) {
            Object target = transform(flags, patch("run", "()V", null), patch("flag", null, "true"),
                    patch("number", "()I", "0"), patch("wide", null, "9223372036854775807"),
                    patch("text", null, "null"), patch("array", null, "{\"preset\":\"EMPTY_ARRAY\"}"),
                    patch("items", null, "{\"preset\":\"EMPTY_LIST\",\"mutable\":true}"),
                    patch("names", null, "{\"preset\":\"EMPTY_SET\"}"),
                    patch("reader", null, "{\"preset\":\"EMPTY_READER\"}"),
                    patch("future", null, "{\"preset\":\"COMPLETED_FUTURE\",\"value\":{\"preset\":\"EMPTY_MAP\"}}"),
                    patch("pending", null, "{\"preset\":\"PENDING_FUTURE\"}"));
            var type = target.getClass();
            type.getMethod("run").invoke(null);
            assertEquals(true,
                    type.getMethod("flag", long.class, double.class, String[].class).invoke(target, 0L, 1d, null));
            assertEquals(0, type.getMethod("number").invoke(target));
            assertEquals(8, type.getMethod("number", int.class).invoke(target, 8));
            assertEquals(Long.MAX_VALUE, type.getMethod("wide").invoke(target));
            assertNull(type.getMethod("text").invoke(target));
            assertEquals(0, ((int[][]) type.getMethod("array").invoke(target)).length);
            List<?> items = (List<?>) type.getMethod("items").invoke(target);
            items.add(null);
            assertEquals(List.of(), type.getMethod("items").invoke(target));
            assertEquals(Set.of(), type.getMethod("names").invoke(target));
            try (var reader = (BufferedReader) type.getMethod("reader").invoke(target)) {
                assertNull(reader.readLine());
            }
            assertEquals(Map.of(), ((CompletableFuture<?>) type.getMethod("future").invoke(target)).getNow(null));
            assertFalse(((CompletableFuture<?>) type.getMethod("pending").invoke(target)).isDone());
        }
    }

    @Test
    void completedNullIsNotPendingAndUnmatchedMethodsStayIntact() throws Exception {
        Object target = transform(0,
                patch("future", null, "{\"preset\":\"COMPLETED_FUTURE\",\"value\":null}"),
                patch("text", "(I)Ljava/lang/String;", "null"),
                new Patch("wrong_static", List.of(new Variant("number", "()I", null, true, List.of(), List.of(),
                        null, PatchCondition.ALWAYS, Variant.Action.RETURN_VALUE, JsonParser.parseString("0"),
                        null, null, null))));
        var type = target.getClass();
        CompletableFuture<?> future = (CompletableFuture<?>) type.getMethod("future").invoke(target);
        assertTrue(future.isDone());
        assertNull(future.join());
        assertEquals("original", type.getMethod("text").invoke(target));
        assertEquals(42, type.getMethod("number").invoke(target));
    }

    @Test
    void storeFieldReplacesInitializedCacheWithEachFreshReturnValue() throws Exception {
        for (int flags : FRAME_FLAGS) {
            Object target = transform(flags, store("load", "cached", "{\"preset\":\"EMPTY_LIST\",\"mutable\":true}"));
            var type = target.getClass();
            var cache = type.getDeclaredField("cached");
            cache.setAccessible(true);
            assertEquals(List.of("initial"), cache.get(target));
            var load = type.getMethod("load");
            var first = (List<?>) load.invoke(target);
            assertSame(first, cache.get(target));
            assertTrue(first.isEmpty());
            first.add(null);
            var second = (List<?>) load.invoke(target);
            assertNotSame(first, second);
            assertTrue(second.isEmpty());
            assertSame(second, cache.get(target));
        }
    }

    @Test
    void storeFieldPreservesImmutableMapAndArrayReturnValues() throws Exception {
        Object target = transform(0, store("lookup", "index", "{\"preset\":\"EMPTY_MAP\"}"),
                store("array", "matrix", "{\"preset\":\"EMPTY_ARRAY\"}"));
        var type = target.getClass();
        var index = type.getDeclaredField("index");
        index.setAccessible(true);
        var map = (Map<?, ?>) type.getMethod("lookup").invoke(target);
        assertSame(map, index.get(target));
        assertEquals(Map.of(), map);
        assertThrows(UnsupportedOperationException.class, () -> map.put(null, null));
        var matrix = type.getDeclaredField("matrix");
        matrix.setAccessible(true);
        var array = (int[][]) type.getMethod("array").invoke(target);
        assertSame(array, matrix.get(target));
        assertEquals(0, array.length);
    }

    @Test
    void invalidStoreFieldSkipsOnlyItsOwnPatch() throws Exception {
        for (String field : List.of("missing", "shared", "fixed", "broader", "inherited")) {
            Object target = transform(0, patch("text", null, "\"changed\""),
                    store("items", field, "{\"preset\":\"EMPTY_LIST\"}"));
            assertEquals("changed", target.getClass().getMethod("text").invoke(target), field);
            assertEquals(List.of("old"), target.getClass().getMethod("items").invoke(target), field);
        }
    }

    @Test
    void storeFieldRejectsIncompatibleRulesBeforeMatching() {
        for (String match : List.of("\"static\":true", "\"returns\":\"I\"", "\"desc\":\"()I\"")) {
            assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                    {"match":{"method":"read",%s},"action":{"type":"RETURN_VALUE","storeField":"cached","value":null}}
                    """.formatted(match)), match);
        }
        assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                {"match":{"method":"read"},"at":%s,"action":{"type":"RETURN_VALUE","storeField":"cached","value":null}}
                """.formatted(START)));
        assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                {"match":{"method":"read"},"action":{"type":"RETURN_VOID","storeField":"cached"}}
                """));
    }

    @Test
    void storeFieldRejectsStaticAndPrimitiveMethodsMatchedByName() throws Exception {
        Object staticTarget = transform(0, store("staticItems", "cached", "{\"preset\":\"EMPTY_LIST\"}"));
        assertEquals(List.of("old"), staticTarget.getClass().getMethod("staticItems").invoke(null));
        Object primitiveTarget = transform(0, store("wide", "count", "0"));
        assertEquals(-1L, primitiveTarget.getClass().getMethod("wide").invoke(primitiveTarget));
    }

    @Test
    void fieldWritesPreserveExistingStateAndStillReturn() throws Exception {
        var refresh = variants("cape", """
                {"match":{"method":"refresh"},"action":{"type":"RETURN_VOID",
                 "setFields":[{"name":"initialized","value":true}]}}
                """);
        var init = variants("init", """
                {"match":{"method":"run"},"action":{"type":"RETURN_VOID","ifNull":"players",
                 "setFields":[{"name":"players","value":{"preset":"EMPTY_MAP","mutable":true}},
                              {"name":"reading","value":false},{"name":"newest","value":{"field":"current"}}]}}
                """);
        for (int flags : FRAME_FLAGS) {
            Object target = transform(flags, refresh, init);
            Class<?> type = target.getClass();
            type.getMethod("refresh").invoke(target);
            assertTrue(type.getField("initialized").getBoolean(target));
            var run = type.getMethod("run");
            run.invoke(null);
            assertEquals("local", type.getField("newest").get(null));
            assertFalse(type.getField("reading").getBoolean(null));
            @SuppressWarnings("unchecked")
            var players = (Map<String, String>) type.getField("players").get(null);
            players.put("player", "cached");
            type.getField("reading").setBoolean(null, true);
            run.invoke(null);
            assertSame(players, type.getField("players").get(null));
            assertTrue(type.getField("reading").getBoolean(null));
        }
    }

    @Test
    void incompatibleFieldWritesRejectTheEntirePlan() throws IOException {
        for (String name : List.of("fixed", "reading", "inherited", "missing", "count")) {
            var patch = variants("invalid", """
                    {"match":{"method":"refresh"},"action":{"type":"RETURN_VOID","setFields":[
                     {"name":"initialized","value":true},{"name":"%s","value":false}]}}
                    """.formatted(name));
            var target = readTarget(0);
            assertThrows(IllegalArgumentException.class,
                    () -> PatchEngine.applyChecked(target, List.of(patch), (p, m) -> {}));
        }
    }

    private static Patch resourcePatch() {
        return variants("resource", """
                {"match":{"method":"bundled","desc":"(JLjava/lang/String;)Ljava/io/BufferedReader;"},
                 "at":{"type":"INVOKE","owner":"java/lang/String","name":"trim",
                       "desc":"()Ljava/lang/String;","catch":"java/lang/Exception"},
                 "action":{"type":"RETURN_VALUE","value":{"preset":"RESOURCE_READER","pathArgument":1}}}
                """);
    }

    @Test
    void resourceReaderRejectsSwitchesBeforeReplayingThem() throws IOException {
        var patch = resourcePatch();
        for (boolean table : new boolean[]{true, false}) {
            for (boolean hasKey : new boolean[]{true, false}) {
                var target = readTarget(0);
                var code = patch.select(target).method().instructions;
                var next = new LabelNode();
                code.insert(next);
                code.insert(table ? new TableSwitchInsnNode(0, 0, next, next)
                        : new LookupSwitchInsnNode(next, new int[]{0}, new LabelNode[]{next}));
                if (hasKey) code.insert(new InsnNode(Opcodes.ICONST_0));
                assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(target, List.of(patch)).get(patch.id()));
            }
        }
    }

    @Test
    void resourceReaderRejectsTruncatedLocalsAndStackUnderflow() throws IOException {
        var patch = resourcePatch();
        var truncated = readTarget(0);
        patch.select(truncated).method().maxLocals = 2; // The long occupies both slots.
        assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(truncated, List.of(patch)).get(patch.id()));

        var underflow = readTarget(0);
        patch.select(underflow).method().instructions.insert(new InsnNode(Opcodes.POP));
        assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(underflow, List.of(patch)).get(patch.id()));
        var error = assertThrows(IllegalArgumentException.class,
                () -> PatchEngine.applyChecked(underflow, List.of(patch), (p, m) -> assertNotNull(m)));
        assertTrue(error.getMessage().contains("Invalid RESOURCE_READER prefix"));
    }

    @Test
    void resourceReaderUsesPathAfterWideArgumentAndKeepsOriginalCatch() throws Exception {
        var patch = resourcePatch();
        for (int flags : FRAME_FLAGS) {
            Class<?> type = transform(flags, patch).getClass();
            var read = type.getMethod("bundled", long.class, String.class);
            try (var reader = (BufferedReader) read.invoke(null, 1L, "META-INF/smsn/patches.json")) {
                assertTrue(JsonParser.parseReader(reader).isJsonArray());
            }
            assertNull(read.invoke(null, 1L, "missing-smsn-resource.txt"));
        }
    }
}
