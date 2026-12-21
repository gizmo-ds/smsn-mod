package dev.aika.smsn.api;

import dev.aika.smsn.SMSN;
//? if fabric {
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
//?} elif forge {
/*import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.forgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
*///?} else {
/*import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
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
        //? if fabric {
        try {
            return VersionPredicate.parse(versionRange).test(Version.parse(version));
        } catch (VersionParsingException e) {
            SMSN.LOGGER.error("Invalid version {} or range {}", version, versionRange, e);
            return false;
        }
        //?} else {
        /*try {
            return VersionRange.createFromVersionSpec(versionRange).containsVersion(new DefaultArtifactVersion(version));
        } catch (InvalidVersionSpecificationException e) {
            SMSN.LOGGER.error("Invalid version range {}", versionRange, e);
            return false;
        }
        *///?}
    }

    public record ModInfo(String modId, String name, String version) {
    }
}
