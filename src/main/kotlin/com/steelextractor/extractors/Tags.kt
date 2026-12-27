package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.steelextractor.SteelExtractor
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer

class Tags : SteelExtractor.Extractor {
    override fun fileName(): String {
        return "steel-registry/build_assets/tags.json"
    }

    override fun extract(server: MinecraftServer): JsonElement = JsonObject().apply {
        add("block", nonVanillaTags(BuiltInRegistries.BLOCK))
        add("item", nonVanillaTags(BuiltInRegistries.ITEM))
    }

    /** Tags and their entries are sorted because neither has a stable order between runs. */
    private fun <T : Any> nonVanillaTags(registry: Registry<T>): JsonObject {
        val tags = sortedMapOf<String, List<String>>()
        registry.getTags().forEach { tag ->
            val key = tag.key().location()
            if (tag.size() > 0 && key.namespace != "minecraft") {
                tags[key.toString()] = tag.mapNotNull { it.unwrapKey().orElse(null)?.identifier()?.toString() }.sorted()
            }
        }

        return JsonObject().apply {
            for ((key, entries) in tags) {
                add(key, JsonArray().apply { entries.forEach(::add) })
            }
        }
    }
}
