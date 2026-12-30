package com.terraformersmc.terrestria.feature.structure.volcano;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.terraformersmc.biolith.api.biomeperimeters.BiomePerimeters;
import com.terraformersmc.terrestria.Terrestria;
import com.terraformersmc.terrestria.init.TerrestriaBiomes;
import com.terraformersmc.terrestria.init.TerrestriaStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.jspecify.annotations.NullMarked;

import java.util.Optional;
import java.util.function.Function;

@NullMarked
public class VolcanoStructure extends Structure {
    public static final MapCodec<VolcanoStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(VolcanoStructure.settingsCodec(instance),
			IntProviders.NON_NEGATIVE_CODEC.fieldOf("height").forGetter(arg -> arg.height),
			Codec.INT.fieldOf("base_y").forGetter(arg -> arg.baseY),
			Codec.BOOL.fieldOf("thin_if_tall").forGetter(arg -> arg.thinIfTall)
		).apply(instance, VolcanoStructure::new));

	public final IntProvider height;
	public final int baseY;
	public final boolean thinIfTall;

	public VolcanoStructure(VolcanoStructure.StructureSettings config, IntProvider height, int baseY, boolean thinIfTall) {
		super(config);

		this.height = height;
		this.baseY = baseY;
		this.thinIfTall = thinIfTall;
	}

	@Override
	public Optional<GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
		int seaLevel = context.chunkGenerator().getSeaLevel();

		Holder<Biome> biome = context.noiseBiomeResolver()
				.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));

		if (biome.is(TerrestriaBiomes.VOLCANIC_ISLAND)) {
			Function<BlockPos, Holder<Biome>> getBiomeFunction = (BlockPos pos) ->
				context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ()));

			// Shore volcanoes at the edges and regular volcanoes in the center.
			int distance = BiomePerimeters.getOrCreateInstance(
					context.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(TerrestriaBiomes.VOLCANIC_ISLAND).value(), 40)
					.getPerimeterDistance(getBiomeFunction, new BlockPos(x, seaLevel, z));

			if (this.baseY < seaLevel - 10 && distance >= 20) {
				return Optional.empty();
			}
			if (this.baseY >= seaLevel - 10 && distance < 20) {
				return Optional.empty();
			}
		} else if (!Terrestria.getConfigManager().getGeneralConfig().areOceanVolcanoesEnabled()) {
			// No need to consider starting a structure outside Volcanic Island unless sea volcanoes are enabled.
			return Optional.empty();
		}

		return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, collector -> this.addPieces(collector, context));
	}

	private void addPieces(StructurePiecesBuilder collector, Structure.GenerationContext context) {
		collector.addPiece(new VolcanoGenerator(context.random(), context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ(), height, baseY, thinIfTall));
	}

	@Override
	public StructureType<?> type() {
		return TerrestriaStructures.VOLCANO_STRUCTURE_TYPE;
	}
}
