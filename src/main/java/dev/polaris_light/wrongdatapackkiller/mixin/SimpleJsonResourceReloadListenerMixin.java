package dev.polaris_light.wrongdatapackkiller.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.polaris_light.wrongdatapackkiller.dump.DataPackDumpStore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.Reader;
import java.util.Map;

@Mixin(SimpleJsonResourceReloadListener.class)
public class SimpleJsonResourceReloadListenerMixin {
    @Inject(method = "scanDirectory", at = @At("HEAD"))
    private static void wrongdatapackkiller$begin(ResourceManager resourceManager, String directory, Gson gson, Map<ResourceLocation, JsonElement> output, CallbackInfo ci) {
        DataPackDumpStore.begin(resourceManager);
    }

    @WrapOperation(method = "scanDirectory", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/GsonHelper;fromJson(Lcom/google/gson/Gson;Ljava/io/Reader;Ljava/lang/Class;)Ljava/lang/Object;"))
    private static <T> T wrongdatapackkiller$parse(Gson gson, Reader reader, Class<T> clazz, Operation<T> original,
                                                   @Local(index = 6) Map.Entry<ResourceLocation, Resource> entry,
                                                   @Local(index = 7) ResourceLocation fileLocation,
                                                   @Local(index = 8) ResourceLocation id) {
        try {
            T value = original.call(gson, reader, clazz);
            DataPackDumpStore.record(id, entry.getValue(), fileLocation);
            return value;
        } catch (RuntimeException error) {
            DataPackDumpStore.dump(id, entry.getValue(), fileLocation, error);
            throw error;
        }
    }
}
