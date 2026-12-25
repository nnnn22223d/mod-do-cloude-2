package com.constelarium.registry;

import com.constelarium.Constelarium;
import com.constelarium.block.AltarBlock;
import com.constelarium.entity.SpellField;
import com.constelarium.entity.StarBolt;
import com.constelarium.entity.VoidHerald;
import com.constelarium.item.*;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

public class ModRegistry {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Constelarium.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Constelarium.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Constelarium.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Constelarium.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Constelarium.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constelarium.ID);

    public static final RegistryObject<Block> ORE = block("astralite_ore", () -> ore(Blocks.IRON_ORE));
    public static final RegistryObject<Block> DEEP_ORE = block("deepslate_astralite_ore", () -> ore(Blocks.DEEPSLATE_IRON_ORE));
    public static final RegistryObject<Block> ALTAR = block("astral_altar", () -> new AltarBlock(BlockBehaviour.Properties.of()
            .strength(3f, 6f).requiresCorrectToolForDrops().lightLevel(s -> 9).sound(SoundType.AMETHYST).noOcclusion()));

    public static final RegistryObject<Item> APPRENTICE_STAFF = ITEMS.register("apprentice_staff",
            () -> new StaffItem(1f, 1f, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASTRAL_STAFF = ITEMS.register("astral_staff",
            () -> new StaffItem(1.3f, 0.8f, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire",
            () -> new GrimoireItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SHARD = simple("astralite_shard", new Item.Properties());
    public static final RegistryObject<Item> ELIXIR = ITEMS.register("ether_elixir", () -> new ElixirItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AMULET = simple("ether_amulet", new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final RegistryObject<Item> STAR_HEART = simple("star_heart", new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    public static final RegistryObject<Item> VOID_SIGIL = simple("void_sigil", new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    public static final RegistryObject<EntityType<StarBolt>> STAR_BOLT = ENTITIES.register("star_bolt",
            () -> EntityType.Builder.<StarBolt>of(StarBolt::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(8).updateInterval(2).noSave().build("star_bolt"));
    public static final RegistryObject<EntityType<SpellField>> SPELL_FIELD = ENTITIES.register("spell_field",
            () -> EntityType.Builder.<SpellField>of(SpellField::new, MobCategory.MISC).sized(0.2f, 0.2f)
                    .clientTrackingRange(8).noSave().build("spell_field"));
    public static final RegistryObject<EntityType<VoidHerald>> VOID_HERALD = ENTITIES.register("void_herald",
            () -> EntityType.Builder.<VoidHerald>of(VoidHerald::new, MobCategory.MONSTER).sized(1.4f, 2.4f)
                    .clientTrackingRange(10).fireImmune().build("void_herald"));

    public static final RegistryObject<SimpleParticleType> STAR = particle("star");
    public static final RegistryObject<SimpleParticleType> GLOW = particle("glow");
    public static final RegistryObject<SimpleParticleType> RUNE = particle("rune");
    public static final RegistryObject<SimpleParticleType> VOID = particle("void");

    public static final Map<String, RegistryObject<SoundEvent>> SOUND = new LinkedHashMap<>();
    static {
        for (String n : new String[]{"cast", "impact", "dash", "shield", "heal", "lens", "vortex", "meteor", "explosion",
                "charge", "ritual", "learn", "fail", "herald_ambient", "herald_hurt", "herald_death"}) {
            SOUND.put(n, SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(Constelarium.id(n))));
        }
    }

    public static SoundEvent sound(String name) { return SOUND.get(name).get(); }

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.constelarium"))
                .icon(() -> new ItemStack(ASTRAL_STAFF.get()))
                .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
                .build());
    }

    private static Block ore(Block base) {
        return new DropExperienceBlock(BlockBehaviour.Properties.copy(base).lightLevel(s -> 3), UniformInt.of(2, 5));
    }

    private static RegistryObject<Block> block(String name, java.util.function.Supplier<Block> sup) {
        RegistryObject<Block> b = BLOCKS.register(name, sup);
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static RegistryObject<Item> simple(String name, Item.Properties p) { return ITEMS.register(name, () -> new Item(p)); }

    private static RegistryObject<SimpleParticleType> particle(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
        PARTICLES.register(bus); SOUNDS.register(bus); TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(VOID_HERALD.get(), VoidHerald.attributes().build()));
    }
}
