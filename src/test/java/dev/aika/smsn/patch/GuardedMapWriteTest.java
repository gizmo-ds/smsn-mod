package dev.aika.smsn.patch;

import dev.aika.smsn.SMSN;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.*;

import static dev.aika.smsn.patch.PatchTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class GuardedMapWriteTest {
    public static class Cache {
        public static final Object NONE = new Object();
        public static Map<String, Object> entries;
        public static int calls;
        // A branch and a two-slot parameter exercise both compressed and expanded stack maps.
        public static void download(long marker) {
            if (marker > 0) calls++;
        }

        public final String key = "local";
        public final String[] data = {"item"};
        public Map<String, String[]> result;
        public final Map<?, ?> fixed = Map.of();
        public Object unknown;
        public int count;
        public List<String> list;
        public Set<String> set;
        public Collection<String> collection;
        public ArrayList<String> arrayList;
        public HashSet<String> hashSet;
        public HashMap<String, String> hashMap;
        public void refresh() { throw new AssertionError(); }
    }

    private static Patch write(String guard, String destination, String source) {
        return variants("write", """
                {"match":{"method":"refresh"},"action":{"type":"RETURN_VOID","ifEmpty":"%s",
                 "setFields":[{"name":"count","value":1},{"name":"%s","value":{
                 "preset":"SINGLETON_MAP","key":{"field":"key"},"value":{"field":"%s"}}}]}}
                """.formatted(guard, destination, source));
    }

    @Test
    void seedsAnEmptyCacheOnlyWhenBlockedAndPreservesPopulatedAndNullCaches() throws Exception {
        var patch = variants("cache", """
                {"match":{"method":"download"},"when":{"config":"unionLibCosmeticsFeature","equals":false},
                 "action":{"type":"RETURN_VOID","ifEmpty":"entries","setFields":[
                 {"name":"entries","value":{"preset":"SINGLETON_MAP","key":"","value":{"field":"NONE"}}}]}}
                """);
        boolean previous = SMSN.CONFIG.unionLibCosmeticsFeature;
        try {
            for (int flags : FRAME_FLAGS) {
                var node = readClass(Cache.class, flags);
                PatchEngine.applyChecked(node, List.of(patch), (p, m) -> assertNotNull(m));
                var type = instantiate(node).getClass();
                var download = type.getMethod("download", long.class);
                var entries = type.getField("entries");
                SMSN.CONFIG.unionLibCosmeticsFeature = false;
                download.invoke(null, 1L);
                assertNull(entries.get(null));
                entries.set(null, Map.of());
                download.invoke(null, 1L);
                var seeded = (Map<?, ?>) entries.get(null);
                assertEquals(1, seeded.size());
                assertSame(type.getField("NONE").get(null), seeded.get(""));
                assertThrows(UnsupportedOperationException.class, seeded::clear);
                var existing = Map.of("saved", new Object());
                entries.set(null, existing);
                download.invoke(null, 1L);
                assertSame(existing, entries.get(null));
                assertEquals(0, type.getField("calls").getInt(null));
                SMSN.CONFIG.unionLibCosmeticsFeature = true;
                entries.set(null, Map.of());
                download.invoke(null, 1L);
                assertEquals(Map.of(), entries.get(null));
                assertEquals(1, type.getField("calls").getInt(null));
            }
        } finally {
            SMSN.CONFIG.unionLibCosmeticsFeature = previous;
        }
    }

    @Test
    void instanceGuardsControlTheWholeWriteGroupAndAllowReferenceOperands() throws Exception {
        Map<String, Object> guards = Map.of("list", new ArrayList<>(), "set", new HashSet<>(),
                "collection", new ArrayList<>(), "arrayList", new ArrayList<>(),
                "hashSet", new HashSet<>(), "hashMap", new HashMap<>());
        for (int flags : FRAME_FLAGS) {
            for (String guard : guards.keySet()) {
                var node = readClass(Cache.class, flags);
                PatchEngine.applyChecked(node, List.of(write(guard, "result", "data")), (p, m) -> assertNotNull(m));
                var cache = instantiate(node);
                var type = cache.getClass();
                var refresh = type.getMethod("refresh");
                var count = type.getField("count");
                var field = type.getField(guard);
                Object populated = switch (guard) {
                    case "set", "hashSet" -> new HashSet<>(Set.of("saved"));
                    case "hashMap" -> new HashMap<>(Map.of("saved", "value"));
                    default -> new ArrayList<>(List.of("saved"));
                };
                field.set(cache, populated);
                refresh.invoke(cache);
                assertEquals(0, count.getInt(cache));
                assertNull(type.getField("result").get(cache));
                field.set(cache, guards.get(guard));
                refresh.invoke(cache);
                assertEquals(1, count.getInt(cache));
                var result = (Map<?, ?>) type.getField("result").get(cache);
                assertSame(type.getField("data").get(cache), result.get("local"));
            }
        }
    }

    @Test
    void rejectsMalformedGuardsAndMapOperandsBeforeSelectingClasses() {
        String map = "{\"preset\":\"SINGLETON_MAP\",\"key\":\"\",\"value\":{\"field\":\"NONE\"}}";
        String writes = "\"setFields\":[{\"name\":\"entries\",\"value\":%s}]";
        for (String fields : List.of("\"ifEmpty\":\"entries\"",
                "\"ifEmpty\":\"entries\",\"ifNull\":\"entries\"," + writes.formatted(map),
                writes.formatted(map.replace("\"key\":\"\",", "")),
                writes.formatted(map.replace("\"key\":\"\"", "\"key\":false")),
                writes.formatted(map.replace("\"NONE\"", "\"other.NONE\"")),
                writes.formatted(map.replace("\"NONE\"", "\"NONE\",\"extra\":true")),
                writes.formatted("{\"preset\":\"COMPLETED_FUTURE\",\"value\":" + map + "}"))) {
            assertThrows(IllegalArgumentException.class, () -> variants("invalid", """
                    {"match":{"method":"download"},"action":{"type":"RETURN_VOID",%s}}
                    """.formatted(fields)), fields);
        }
    }

    @Test
    void fieldDriftRejectsTheEntirePlanBeforeAnyWrite() throws IOException {
        for (var patch : List.of(write("unknown", "result", "data"), write("entries", "result", "data"),
                write("missing", "result", "data"), write("list", "fixed", "data"),
                write("list", "hashMap", "data"), write("list", "result", "NONE"),
                write("list", "result", "count"), write("list", "result", "missing"))) {
            var node = readClass(Cache.class, 0);
            var code = patch.select(node).method().instructions;
            var before = code.toArray();
            assertEquals(PatchStatus.SKIPPED, PatchEngine.apply(node, List.of(patch)).get(patch.id()));
            assertArrayEquals(before, code.toArray());
            assertThrows(IllegalArgumentException.class,
                    () -> PatchEngine.applyChecked(node, List.of(patch), (p, m) -> assertNotNull(m)));
        }
    }
}
