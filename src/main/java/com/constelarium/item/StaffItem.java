package com.constelarium.item;

import com.constelarium.spell.Mage;
import com.constelarium.spell.SpellCasting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class StaffItem extends Item {
    private final float power, cooldownScale;

    public StaffItem(float power, float cooldownScale, Properties props) {
        super(props);
        this.power = power;
        this.cooldownScale = cooldownScale;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) Mage.cycle(sp, -1);
            else if (SpellCasting.cast(sp, power, cooldownScale)) sp.swing(hand, true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("✦ x" + power + "  ⏳ x" + cooldownScale));
    }
}
