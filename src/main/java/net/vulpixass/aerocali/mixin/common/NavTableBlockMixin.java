package net.vulpixass.aerocali.mixin.common;

import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlock;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.vulpixass.aerocali.data.AerocaliDataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NavTableBlock.class)
public abstract class NavTableBlockMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void aerocali$preventTrackerCompassRemoval(ItemStack itemStack, BlockState blockState, Level level, BlockPos blockPos, Player player,
                                                       InteractionHand interactionHand, BlockHitResult blockHitResult, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (level.isClientSide) return;
        BlockEntity be = level.getBlockEntity(blockPos);
        if (!(be instanceof NavTableBlockEntity navTable)) return;

        ItemStack held = navTable.getHeldItem();

        // If the item is tracker-owned → block extraction
        if (!held.isEmpty() && Boolean.TRUE.equals(held.get(AerocaliDataComponents.TRACKER_OWNED.get()))) {
            // Player is trying to remove the item → deny
            cir.setReturnValue(ItemInteractionResult.FAIL);
        }
    }
}
