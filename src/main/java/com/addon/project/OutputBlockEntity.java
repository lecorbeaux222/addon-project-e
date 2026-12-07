package com.addon.project;

import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.api.proxy.ITransmutationProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.math.BigInteger;
import java.util.UUID;

public class OutputBlockEntity extends BlockEntity implements IItemHandler {
    private UUID owner;
    private ItemStack outputstack = ItemStack.EMPTY;
    private final ItemStackHandler buffer = new ItemStackHandler(1);
    private long nextExtractTick= 0;
    private static final int COOLDOWN_TICKS = 16;

    public OutputBlockEntity(BlockPos pos, BlockState state) {
        super(addonprojecte.OUTPUT_BLOCK_ENTITY.get(), pos, state);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public UUID getOwner() {
        return owner;
    }

    private IKnowledgeProvider getProvider() {
        return owner == null ? null : ITransmutationProxy.INSTANCE.getKnowledgeProviderFor(owner);
    }

    public BigInteger getOwnerEmc() {
        if (owner == null) return BigInteger.ZERO;
        IKnowledgeProvider provider = ITransmutationProxy.INSTANCE.getKnowledgeProviderFor(owner);
        return provider.getEmc();
    }

    public boolean setOutputItem(ItemStack stack){
        if (stack.isEmpty() || IEMCProxy.INSTANCE.getValue(stack) <= 0) return false;
        this.outputstack  = stack.copyWithCount(1);
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner!= null) tag.putUUID("owner", owner);
        if (!outputstack.isEmpty()) tag.put("output", outputstack.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        outputstack = tag.contains("output")
                ? ItemStack.parse(registries, tag.get("output")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (outputstack.isEmpty()) return ItemStack.EMPTY;
        return outputstack.copyWithCount(outputstack.getMaxStackSize());
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0 || owner == null || outputstack.isEmpty()) return ItemStack.EMPTY;
        if (level == null) return  ItemStack.EMPTY;
        long now = level.getGameTime();
        if (now < nextExtractTick) return ItemStack.EMPTY;

        long unit = IEMCProxy.INSTANCE.getValue(outputstack);
        if (unit <= 0) return ItemStack.EMPTY;

        IKnowledgeProvider provider = getProvider();
        if (provider == null) return ItemStack.EMPTY;
        BigInteger emc = getOwnerEmc();
        BigInteger unitBig = BigInteger.valueOf(unit);

        int wanted = Math.min(amount, outputstack.getMaxStackSize());
        int affordable = emc.divide(unitBig).min(BigInteger.valueOf(wanted)).intValue();
        if (affordable <= 0) return ItemStack.EMPTY;

        if (!simulate) {
            nextExtractTick = now + COOLDOWN_TICKS;
            provider.setEmc(emc.subtract(unitBig.multiply(BigInteger.valueOf(affordable))));
            if (level != null && !level.isClientSide() && level.getServer() != null) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
                if (player != null) provider.syncEmc(player);
            }
        }
        return outputstack.copyWithCount(affordable);
    }

    @Override
    public int getSlotLimit(int slot) {
        return outputstack.isEmpty() ? 64 : outputstack.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack){
        return false;
    }
}
