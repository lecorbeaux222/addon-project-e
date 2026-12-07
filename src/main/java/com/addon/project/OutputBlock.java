package com.addon.project;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class OutputBlock extends BaseEntityBlock {
    public static final MapCodec<OutputBlock> CODEC = simpleCodec(OutputBlock::new);

    public OutputBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OutputBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {

        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof OutputBlockEntity be) {
            be.setOwner(player.getUUID());
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof OutputBlockEntity be) {
                if (be.getOwner() == null) be.setOwner(player.getUUID());
                if (player.getUUID().equals(be.getOwner())) {
                    if (be.setOutputItem(stack)) {
                        player.displayClientMessage(Component.literal("output defined to: " + stack.getHoverName().getString()), true);
                    } else {
                        player.displayClientMessage(Component.literal("this item doesn't have EMC"), true);
                    }
                }
            }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof OutputBlockEntity be && player.getUUID().equals(be.getOwner())) {
            ItemStack out = be.extractItem(0, 1, false);
            if (!out.isEmpty()) player.getInventory().placeItemBackInInventory(out);
            else player.displayClientMessage(Component.literal("not enought EMC"), true);
        }
        return  InteractionResult.sidedSuccess(level.isClientSide());
    }
}

