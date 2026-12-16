package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.mojang.serialization.JsonOps
import com.steelextractor.SteelExtractor
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.RegistryOps
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.component.SuspiciousStewEffects as VanillaSuspiciousStewEffects
import net.minecraft.world.level.block.SuspiciousEffectHolder

/** Extracts the suspicious stew effects supplied by vanilla `SuspiciousEffectHolder` items. */
class SuspiciousStewEffects : SteelExtractor.Extractor {
    override fun fileName(): String = "steel-registry/build_assets/suspicious_stew_effects.json"

    override fun extract(server: MinecraftServer): JsonElement {
        val registryOps = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess())
        val holders = JsonArray()

        for (item in BuiltInRegistries.ITEM) {
            val holder = SuspiciousEffectHolder.tryGet(item) ?: continue
            val effects = VanillaSuspiciousStewEffects.CODEC
                .encodeStart(registryOps, holder.suspiciousEffects)
                .getOrThrow()

            holders.add(
                JsonObject().apply {
                    addProperty("item", BuiltInRegistries.ITEM.getKey(item).toString())
                    add("effects", effects)
                },
            )
        }

        return holders
    }
}
