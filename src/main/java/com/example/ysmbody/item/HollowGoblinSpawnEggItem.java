package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.entity.GoblinEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

public class HollowGoblinSpawnEggItem extends DeferredSpawnEggItem {
    public HollowGoblinSpawnEggItem(Item.Properties props) {
        super(YsmBodyMod.GOBLIN_ENTITY, 0x3D6B2A, 0xE573B8, props);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel srvLevel)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState state = level.getBlockState(clickedPos);
        BlockPos spawnPos = state.getCollisionShape(level, clickedPos).isEmpty() ? clickedPos : clickedPos.relative(face);

        GoblinEntity goblin = YsmBodyMod.GOBLIN_ENTITY.get().create(srvLevel);
        if (goblin != null) {
            goblin.setForceSpawnWithHollow(true);
            goblin.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                    srvLevel.random.nextFloat() * 360.0F, 0.0F);
            goblin.finalizeSpawn(srvLevel, srvLevel.getCurrentDifficultyAt(spawnPos), MobSpawnType.SPAWN_EGG, null);
            srvLevel.addFreshEntity(goblin);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResult.CONSUME;
        }
        return super.useOn(context);
    }
}
