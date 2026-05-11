package dev.polaris_light.wrongdatapackkiller.dump;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public final class DataPackDumpStore {
    private static final Set<String> DUMPED = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceLocation, ResourceOrigin> ORIGINS = new ConcurrentHashMap<>();
    private static final AtomicReference<ResourceManager> CURRENT_MANAGER = new AtomicReference<>();

    private DataPackDumpStore() {
    }

    public static void begin(ResourceManager resourceManager) {
        ResourceManager previous = CURRENT_MANAGER.getAndSet(resourceManager);
        if (previous != resourceManager) {
            DUMPED.clear();
            ORIGINS.clear();
        }
    }

    public static void record(ResourceLocation id, Resource resource, ResourceLocation fileLocation) {
        ORIGINS.put(id, new ResourceOrigin(resource, fileLocation));
    }

    public static void dump(ResourceLocation id, Resource resource, ResourceLocation fileLocation, Throwable error) {
        String key = id + "@" + resource.sourcePackId();
        if (!DUMPED.add(key)) {
            return;
        }

        Path base = FMLPaths.GAMEDIR.get().resolve("wrongdatapackkiller");
        Path dataTarget = base.resolve("data").resolve(fileLocation.getNamespace()).resolve(fileLocation.getPath());
        Path sourceTarget = base.resolve("source").resolve(fileLocation.getNamespace()).resolve(fileLocation.getPath() + ".source.txt");
        try {
            Files.createDirectories(dataTarget.getParent());
            Files.createDirectories(sourceTarget.getParent());
            try (InputStream in = resource.open()) {
                Files.copy(in, dataTarget, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.writeString(sourceTarget,
                    "sourcePackId=" + resource.sourcePackId() + System.lineSeparator() +
                            "pack=" + resource.source().location() + System.lineSeparator() +
                            "resource=" + fileLocation + System.lineSeparator() +
                            "id=" + id + System.lineSeparator() +
                            "error=" + error,
                    StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static void dumpParsed(ResourceLocation id, Throwable error) {
        ResourceOrigin origin = ORIGINS.get(id);
        if (origin != null) {
            dump(id, origin.resource(), origin.fileLocation(), error);
        }
    }

    public static void dumpCurrent(ResourceLocation id, Throwable error) {
        ResourceOrigin origin = ORIGINS.get(id);
        if (origin != null) {
            dump(id, origin.resource(), origin.fileLocation(), error);
        }
    }

    public record ResourceOrigin(Resource resource, ResourceLocation fileLocation) {
    }
}
