package com.steelextractor.extractors

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.steelextractor.SteelExtractor
import it.unimi.dsi.fastutil.objects.Object2IntMap
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FireBlock

/** Extracts vanilla's `FireBlock` ignite and burn odds. */
class FireFlammables : SteelExtractor.Extractor {
    override fun fileName(): String {
        return "steel-core/build/fire_flammables.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val fire = Blocks.FIRE as FireBlock
        val igniteOdds = getOddsMap(fire, "igniteOdds")
        val burnOdds = getOddsMap(fire, "burnOdds")

        check(igniteOdds.size == burnOdds.size) {
            "FireBlock igniteOdds (${igniteOdds.size}) and burnOdds (${burnOdds.size}) sizes differ"
        }

        val entries = mutableListOf<Pair<String, JsonObject>>()
        for (block in BuiltInRegistries.BLOCK) {
            val ignite = igniteOdds.getInt(block)
            val burn = burnOdds.getInt(block)
            if (ignite == 0 && burn == 0) continue

            val odds = JsonObject()
            odds.addProperty("ignite", ignite)
            odds.addProperty("burn", burn)
            entries.add(BuiltInRegistries.BLOCK.getKey(block).path to odds)
        }
        entries.sortBy { it.first }

        val topLevelJson = JsonObject()
        for ((name, odds) in entries) {
            topLevelJson.add(name, odds)
        }
        return topLevelJson
    }

    private fun getOddsMap(fire: FireBlock, fieldName: String): Object2IntMap<Block> {
        val field = FireBlock::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return field.get(fire) as Object2IntMap<Block>
    }
}
