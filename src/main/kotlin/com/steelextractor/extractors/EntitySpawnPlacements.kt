package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.steelextractor.SteelExtractor
import net.minecraft.SharedConstants
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.SpawnPlacementType
import net.minecraft.world.entity.SpawnPlacementTypes
import net.minecraft.world.entity.SpawnPlacements

class EntitySpawnPlacements : SteelExtractor.Extractor {
    override fun fileName(): String = "steel-registry/build_assets/entity_spawn_placements.json"

    override fun extract(server: MinecraftServer): JsonObject {
        val registeredTypes = registeredTypes()
        val placements = JsonArray()
        BuiltInRegistries.ENTITY_TYPE
            .filter { it in registeredTypes }
            .sortedBy { BuiltInRegistries.ENTITY_TYPE.getKey(it).toString() }
            .forEach { placements.add(placement(it)) }

        return JsonObject().apply {
            addProperty("minecraft_version", SharedConstants.getCurrentVersion().id())
            add("placements", placements)
        }
    }

    /** The public getters return defaults for unregistered types, so only the private map tells them apart. */
    private fun registeredTypes(): Set<*> {
        val field = try {
            SpawnPlacements::class.java.getDeclaredField("DATA_BY_TYPE")
        } catch (e: NoSuchFieldException) {
            throw IllegalStateException("Expected SpawnPlacements.DATA_BY_TYPE to hold the registered spawn placements", e)
        }
        field.isAccessible = true
        return (field.get(null) as Map<*, *>).keys
    }

    private fun placement(type: EntityType<*>) = JsonObject().apply {
        addProperty("entity_type", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString())
        addProperty("placement_type", placementTypeName(SpawnPlacements.getPlacementType(type)))
        addProperty("heightmap", SpawnPlacements.getHeightmapType(type).serializationKey.lowercase())
    }

    private fun placementTypeName(type: SpawnPlacementType): String = when (type) {
        SpawnPlacementTypes.NO_RESTRICTIONS -> "no_restrictions"
        SpawnPlacementTypes.IN_WATER -> "in_water"
        SpawnPlacementTypes.IN_LAVA -> "in_lava"
        SpawnPlacementTypes.ON_GROUND -> "on_ground"
        else -> error("Unknown spawn placement type $type")
    }
}
