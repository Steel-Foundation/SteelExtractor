package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.tree.LiteralCommandNode
import com.steelextractor.SteelExtractor
import net.minecraft.commands.CommandBuildContext
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.MinecraftServer

/** Vanilla keeps only converted parse/suggestion trees at runtime, so rebuild the source-aware tree. */
internal fun vanillaCommandDispatcher(server: MinecraftServer): CommandDispatcher<CommandSourceStack> {
    val dispatcher = CommandDispatcher<CommandSourceStack>()
    net.minecraft.commands.Commands.registerVanillaCommands(
        dispatcher,
        net.minecraft.commands.Commands.CommandSelection.DEDICATED,
        CommandBuildContext.simple(server.worldData.enabledFeatures())
    )
    return dispatcher
}

class Commands : SteelExtractor.Extractor {
    override fun fileName(): String {
        // This should be placed in the Steel-Docs repository.
        return "commands.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val commands = JsonArray()

        for (node in vanillaCommandDispatcher(server).root.children) {
            if (node !is LiteralCommandNode<*>) continue
            val element = JsonObject()
            element.addProperty("name", "/" + node.name)
            val redirect = (node.redirect as? LiteralCommandNode<*>)?.literal
            element.addProperty("class", "/" + (redirect ?: node.literal))
            commands.add(element)
        }

        val output = JsonObject()
        output.add("commands", commands)
        return output
    }
}
