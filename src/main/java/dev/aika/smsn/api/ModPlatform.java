package dev.aika.smsn.api;

import dev.aika.smsn.SMSN;
//? if fabric {
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
//?} elif forge {
/*import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.forgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
*///?} else {
/*import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
*///?}

@SuppressWarnings("unused")
public final class ModPlatform {
    private ModPlatform() {
    }

    public static boolean isClient() {
        //? if fabric {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        //?} else {
        /*return FMLEnvironment.getDist().isClient();
        *///?}
    }

    public static boolean isModLoaded(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().isModLoaded(modId);
        //?} else {
        /*return FMLLoader.getCurrent().getLoadingModList().getModFileById(modId) != null;
        *///?}
    }

    //? if !fabric {
    /*private static IModInfo findMod(String modId) {
        var file = FMLLoader.getCurrent().getLoadingModList().getModFileById(modId);
        if (file == null) return null;
        for (var mod : file.getMods()) {
            if (modId.equals(mod.getModId())) return mod;
        }
        return null;
    }
    *///?}

    public static String getModName(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(container -> container.getMetadata().getName())
                .orElse(null);
        //?} else {
        /*var mod = findMod(modId);
        return mod == null ? null : mod.getDisplayName();
        *///?}
    }

    public static ModInfo getModInfo(String modId) {
        //? if fabric {
        var container = FabricLoader.getInstance().getModContainer(modId);
        if (container.isEmpty()) return null;
        var metadata = container.get().getMetadata();
        return new ModInfo(modId, metadata.getName(), metadata.getVersion().getFriendlyString());
        //?} else {
        /*var mod = findMod(modId);
        if (mod == null) return null;
        return new ModInfo(modId, mod.getDisplayName(), mod.getVersion().toString());
        *///?}
    }

    public static boolean containsVersion(String version, String versionRange) {
        try {
            return checkRuleVersionRange(versionRange, version);
        } catch (IllegalArgumentException e) {
            SMSN.LOGGER.error("Invalid version {} or range {}", version, versionRange, e);
            return false;
        }
    }

    /** One interval on every loader, with native version ordering. A null version validates the bounds only. */
    public static boolean checkRuleVersionRange(String range, String version) {
        int comma = range.indexOf(',');
        boolean includeLower = range.startsWith("[");
        boolean includeUpper = range.endsWith("]");
        if (comma < 1 || comma >= range.length() - 1 || comma != range.lastIndexOf(',')
                || !(includeLower || range.startsWith("(")) || !(includeUpper || range.endsWith(")"))) {
            throw new IllegalArgumentException("Expected a version interval such as [1.0,2.0): " + range);
        }
        String lower = range.substring(1, comma).trim();
        String upper = range.substring(comma + 1, range.length() - 1).trim();
        if (lower.isEmpty() && (includeLower || upper.isEmpty()) || upper.isEmpty() && includeUpper) {
            throw new IllegalArgumentException("Invalid open bound: " + range);
        }
        if (!lower.isEmpty() && !upper.isEmpty()) {
            int order = compareVersions(lower, upper);
            if (order > 0 || order == 0 && !(includeLower && includeUpper)) {
                throw new IllegalArgumentException("Empty version interval: " + range);
            }
        }
        if (version == null) return true;
        return (lower.isEmpty() || compareVersions(version, lower) >= (includeLower ? 0 : 1))
                && (upper.isEmpty() || compareVersions(version, upper) <= (includeUpper ? 0 : -1));
    }

    private static int compareVersions(String left, String right) {
        //? if fabric {
        try {
            return Version.parse(left).compareTo(Version.parse(right));
        } catch (VersionParsingException e) {
            throw new IllegalArgumentException("Invalid version: " + left + " or " + right, e);
        }
        //?} else {
        /*return new DefaultArtifactVersion(left).compareTo(new DefaultArtifactVersion(right));
        *///?}
    }

    public record ModInfo(String modId, String name, String version) {
    }
}
