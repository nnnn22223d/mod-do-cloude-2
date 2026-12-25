package com.constelarium.block;

import com.constelarium.entity.SpellField;
import com.constelarium.registry.ModRegistry;
import com.constelarium.spell.Mage;
import com.constelarium.spell.Spell;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AltarBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15), Block.box(4, 3, 4, 12, 10, 12), Block.box(0, 10, 0, 16, 14, 16));

    public AltarBlock(Properties props) { super(props); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean sigil = held.is(ModRegistry.VOID_SIGIL.get());
        Spell spell = find(held.getItem());
        if (!sigil && spell == null) {
            // mão com outro item segue o uso normal (cajado, grimório...)
            if (!held.isEmpty()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer) say(player, "hint");
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

        int rank = sigil ? 3 : spell.rank, cost = sigil ? 0 : spell.levels;
        if (!level.isNight() || !level.canSeeSky(pos.above())) say(sp, "night");
        else if (spell != null && Mage.knows(sp, spell)) say(sp, "known");
        else if (!sp.isCreative() && (Mage.rank(sp) < rank || sp.experienceLevel < cost)) say(sp, "requires", rank, cost);
        else if (sigil && level.getDifficulty() == Difficulty.PEACEFUL) say(sp, "hint");
        else if (!level.getEntitiesOfClass(SpellField.class, new AABB(pos).inflate(2), SpellField::isRitual).isEmpty()) say(sp, "busy");
        else {
            if (!sp.isCreative()) {
                held.shrink(1);
                sp.giveExperienceLevels(-cost);
            }
            Vec3 at = Vec3.atBottomCenterOf(pos).add(0, 1, 0);
            SpellField field = SpellField.spawn(sp, at, sigil ? SpellField.SUMMON : SpellField.RITUAL, 1f);
            if (spell != null) field.spell(spell);
        }
        return InteractionResult.CONSUME;
    }

    private static Spell find(Item item) {
        for (Spell s : Spell.values()) if (s != Spell.LANCE && s.catalyst() == item) return s;
        return null;
    }

    private static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("msg.constelarium." + key, args), true);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double a = random.nextDouble() * Math.PI * 2;
        level.addParticle(ModRegistry.RUNE.get(), pos.getX() + 0.5 + Math.cos(a) * 0.7, pos.getY() + 0.9,
                pos.getZ() + 0.5 + Math.sin(a) * 0.7, 0, 0.02, 0);
    }
}
