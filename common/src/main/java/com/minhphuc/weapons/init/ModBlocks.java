package com.minhphuc.weapons.init;

import com.minhphuc.weapons.WeaponsMod;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(WeaponsMod.MOD_ID, Registries.BLOCK);

    private static BlockBehaviour.Properties createBarrierProperties(MapColor color, int light) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .lightLevel(state -> light)
                .sound(SoundType.AMETHYST)
                .noOcclusion();
    }

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_NOIR = BLOCKS.register("domain_barrier_noir",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_BLACK, 12)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_ROUGE = BLOCKS.register("domain_barrier_rouge",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_RED, 15)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_BLANC = BLOCKS.register("domain_barrier_blanc",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.SNOW, 15)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_JAUNE = BLOCKS.register("domain_barrier_jaune",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_YELLOW, 15)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_VIOLET = BLOCKS.register("domain_barrier_violet",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_PURPLE, 13)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_BLEU = BLOCKS.register("domain_barrier_bleu",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_BLUE, 14)));

    public static final RegistrySupplier<Block> DOMAIN_BARRIER_VERT = BLOCKS.register("domain_barrier_vert",
            () -> new com.minhphuc.weapons.content.tensura.DomainBarrierBlock(createBarrierProperties(MapColor.COLOR_LIGHT_GREEN, 14)));

    public static final RegistrySupplier<Block> DRAGON_PRISON_BARRIER = BLOCKS.register("dragon_prison_barrier",
            () -> new com.minhphuc.weapons.content.evolution.DragonPrisonBarrierBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_YELLOW)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .lightLevel(state -> 15)
                            .sound(SoundType.AMETHYST)
                            .noOcclusion()
            ));

    public static final RegistrySupplier<Block> ANTI_MAGIC_BARRIER = BLOCKS.register("anti_magic_barrier",
            () -> new com.minhphuc.weapons.content.tensura.AntiMagicBarrierBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_GREEN)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .sound(SoundType.AMETHYST)
                            .noOcclusion()
            ));

    public static final RegistrySupplier<Block> MULTILAYER_BARRIER = BLOCKS.register("multilayer_barrier",
            () -> new com.minhphuc.weapons.content.tensura.MultilayerBarrierBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_BLUE)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .lightLevel(state -> 14)
                            .sound(SoundType.AMETHYST)
                            .noOcclusion()
            ));

    public static final RegistrySupplier<Block> BLACK_FIRE = BLOCKS.register("black_fire",
            () -> new com.minhphuc.weapons.content.tensura.BlackFireBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .noCollission()
                            .instabreak()
                            .sound(SoundType.WOOL)
                            .noLootTable()
                            .noOcclusion()
            ));

    public static final RegistrySupplier<Block> WHITE_FIRE = BLOCKS.register("white_fire",
            () -> new com.minhphuc.weapons.content.tensura.BlackFireBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .noCollission()
                            .instabreak()
                            .lightLevel(state -> 12)
                            .sound(SoundType.WOOL)
                            .noLootTable()
                            .noOcclusion()
            ));

    public static final RegistrySupplier<Block> SPIRIT_SHRINE = BLOCKS.register("spirit_shrine",
            () -> new com.minhphuc.weapons.content.tensura.SpiritShrineBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.GOLD)
                            .strength(4.0F, 1200.0F)
                            .lightLevel(state -> 12)
                            .sound(SoundType.AMETHYST)
            ));

    public static final RegistrySupplier<Block> LABYRINTH_GATEWAY = BLOCKS.register("labyrinth_gateway",
            () -> new com.minhphuc.weapons.content.tensura.LabyrinthGatewayBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(-1.0F, 3600000.0F)
                            .noLootTable()
                            .lightLevel(state -> 14)
                            .sound(SoundType.AMETHYST)
            ));

    // ==========================================
    // MODULE: VÔ HẠN THÀNH (INFINITY CASTLE - NAKIME)
    // ==========================================
    public static final RegistrySupplier<Block> TATAMI_MAT = BLOCKS.register("tatami_mat",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistrySupplier<Block> SHOJI_WALL = BLOCKS.register("shoji_wall",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(1.5F, 4.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistrySupplier<Block> SHOJI_LANTERN_WALL = BLOCKS.register("shoji_lantern_wall",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 4.0F)
                    .lightLevel(state -> 10)
                    .sound(SoundType.WOOD)));

    public static final RegistrySupplier<Block> CASTLE_DARK_PILLAR = BLOCKS.register("castle_dark_pillar",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(3.0F, 12.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistrySupplier<Block> CASTLE_GOLD_TRIM = BLOCKS.register("castle_gold_trim",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(3.5F, 15.0F)
                    .sound(SoundType.METAL)));

    public static final RegistrySupplier<Block> CASTLE_ROOF_TILE = BLOCKS.register("castle_roof_tile",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 12.0F)
                    .sound(SoundType.DEEPSLATE)));

    public static void register() {
        BLOCKS.register();
    }
}
