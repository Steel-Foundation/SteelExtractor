package com.steelextractor.extractors

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.mojang.brigadier.tree.LiteralCommandNode
import com.steelextractor.SteelExtractor
import net.minecraft.commands.CommandSource
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.BlockPos
import net.minecraft.server.MinecraftServer
import net.minecraft.server.permissions.LevelBasedPermissionSet
import net.minecraft.server.permissions.Permission
import net.minecraft.server.permissions.PermissionLevel
import net.minecraft.server.permissions.Permissions
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.CommandBlockEntity


class Permission : SteelExtractor.Extractor {
    override fun fileName(): String {
        return "steel-core/build/permissions_group.json"
    }

    override fun extract(server: MinecraftServer): JsonElement {
        val dispatcher = vanillaCommandDispatcher(server)
        val levels = arrayOf(
            LevelBasedPermissionSet.NO_PERMISSIONS,
            LevelBasedPermissionSet.MODERATOR,
            LevelBasedPermissionSet.GAMEMASTER,
            LevelBasedPermissionSet.ADMIN,
            LevelBasedPermissionSet.ALL_PERMISSIONS
        )
        val perms = Array(5) { mutableSetOf<String>() }
        for (command in dispatcher.root.children) {
            for (i in 0..4) {
                val source = server.createCommandSourceStack(server.overworld()).withPermission(levels[i])
                if (command.requirement.test(source)) {
                    perms[i].add("minecraft:command.${(command as LiteralCommandNode<*>).literal}")
                    break
                }
            }
        }

        // Move op and deop to the owner level to prevent them from allowing permission escalation.
        val moveToOpPermission = arrayOf("minecraft:command.op", "minecraft:command.deop")
        perms[3].removeIf { moveToOpPermission.contains(it) }
        perms[4].addAll(moveToOpPermission)
        for (i in 0..4) {
            if (levels[i].hasPermission(Permissions.COMMANDS_ENTITY_SELECTORS)) {
                perms[i].add("minecraft:selector")
                perms[i].add("minecraft:selector.advanced")
            }
        }
        return JsonObject().apply {
            addProperty("default", PermissionLevel.ALL.serializedName)
            addProperty(
                "op",
                server.operatorUserPermissions().level().serializedName
            )
            addProperty("command_block", getCommandBlockLevel(server).serializedName)
            add("groups", JsonObject().apply {
                val entries = PermissionLevel.entries
                for (i in entries.indices) {
                    add(entries[i].serializedName, JsonObject().apply {
                        add("allow", JsonArray().apply {
                            for (perm in perms[i]) {
                                add(perm)
                            }
                        })
                        if (i > 0) {
                            addProperty("inherits", entries[i - 1].serializedName)
                        }
                    })
                }
            })
        }
    }

    fun getCommandBlockLevel(server: MinecraftServer): PermissionLevel {
        val level = server.overworld()
        val pos = BlockPos.ZERO

        val be = CommandBlockEntity(pos, Blocks.COMMAND_BLOCK.defaultBlockState())
        be.setLevel(level)
        val source = be.commandBlock
            .createCommandSourceStack(level, CommandSource.NULL)

        return levelOf(source)
    }

    private fun levelOf(source: CommandSourceStack): PermissionLevel {
        for (pl in listOf(
            PermissionLevel.OWNERS, PermissionLevel.ADMINS,
            PermissionLevel.GAMEMASTERS, PermissionLevel.MODERATORS
        )) {
            if (source.permissions().hasPermission(Permission.HasCommandLevel(pl))) {
                return pl
            }
        }
        return PermissionLevel.ALL
    }
}
