package com.constelarium.net;

import com.constelarium.Constelarium;
import com.constelarium.client.ClientFx;
import com.constelarium.client.ClientState;
import com.constelarium.spell.Mage;
import com.constelarium.spell.Spell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    public enum Fx { CAST, IMPACT, DASH, LENS, HEAL, AEGIS, WELL, METEOR_MARK, METEOR_HIT, CHARGE, SUPERNOVA, RITUAL, LEARN, VOID }

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Constelarium.id("main"), () -> "1", "1"::equals, "1"::equals);

    public record Sync(float mana, int maxMana, int rank, int xp, int learned, int selected, int[] cooldowns, boolean open) {}
    public record FxMsg(Fx type, double x, double y, double z, double dx, double dy, double dz) {}
    public record Select(int index) {}

    public static void register() {
        CHANNEL.messageBuilder(Sync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeFloat(m.mana); b.writeVarInt(m.maxMana); b.writeVarInt(m.rank); b.writeVarInt(m.xp);
                    b.writeVarInt(m.learned); b.writeVarInt(m.selected); b.writeVarIntArray(m.cooldowns); b.writeBoolean(m.open);
                })
                .decoder(b -> new Sync(b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                        b.readVarInt(), b.readVarInt(), b.readVarIntArray(), b.readBoolean()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.accept(m)))
                .add();
        CHANNEL.messageBuilder(FxMsg.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeEnum(m.type); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
                    b.writeDouble(m.dx); b.writeDouble(m.dy); b.writeDouble(m.dz);
                })
                .decoder(b -> new FxMsg(b.readEnum(Fx.class), b.readDouble(), b.readDouble(), b.readDouble(),
                        b.readDouble(), b.readDouble(), b.readDouble()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.play(m)))
                .add();
        CHANNEL.messageBuilder(Select.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeInt(m.index))
                .decoder(b -> new Select(b.readInt()))
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) Mage.cycle(p, m.index);
                })
                .add();
    }

    public static void sync(ServerPlayer p, boolean openGrimoire) {
        int[] cd = new int[Spell.values().length];
        for (Spell s : Spell.values()) cd[s.ordinal()] = Mage.cooldownLeft(p, s);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Sync(Mage.mana(p), Mage.maxMana(p), Mage.rank(p), Mage.xp(p),
                Mage.learnedMask(p), Mage.selected(p).ordinal(), cd, openGrimoire));
    }

    public static void fx(ServerLevel level, Fx type, Vec3 pos, Vec3 dir) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, 64, level.dimension())),
                new FxMsg(type, pos.x, pos.y, pos.z, dir.x, dir.y, dir.z));
    }

    public static void select(int index) { CHANNEL.sendToServer(new Select(index)); }
}
