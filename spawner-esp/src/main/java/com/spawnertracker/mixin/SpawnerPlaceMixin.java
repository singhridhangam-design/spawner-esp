package com.spawnertracker.mixin;

import com.spawnertracker.SpawnerEspMod;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SpawnerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks into BlockItem.place() after every block placement.
 * If the placed block is a spawner AND a real player placed it,
 * we stamp the block entity with PlayerPlaced=true + the placer's name.
 *
 * This runs on the logical SERVER side (including integrated server in
 * singleplayer), so the tag is written into the world save and gets
 * synced to all clients as part of normal chunk data — no OP needed.
 */
@Mixin(BlockItem.class)
public class SpawnerPlaceMixin {

    @Inject(
        method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;",
        at = @At("RETURN")
    )
    private void onPlace(ItemPlacementContext ctx, CallbackInfoReturnable<ActionResult> cir) {
        World world = ctx.getWorld();

        // Only tag on the logical server; client world is read-only here anyway
        if (world.isClient()) return;

        PlayerEntity player = ctx.getPlayer();
        if (player == null) return;

        BlockPos pos = ctx.getBlockPos();
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof SpawnerBlockEntity spawner)) return;

        // Write our custom tag onto the spawner's NBT
        NbtCompound nbt = spawner.createNbt(world.getRegistryManager());
        nbt.putBoolean(SpawnerEspMod.PLAYER_PLACED_KEY, true);
        nbt.putString(SpawnerEspMod.PLACED_BY_KEY, player.getGameProfile().getName());
        spawner.readNbt(nbt, world.getRegistryManager());
        spawner.markDirty();

        SpawnerEspMod.LOGGER.info("[SpawnerESP] Tagged spawner at {} placed by {}",
                pos, player.getGameProfile().getName());
    }
}
