package com.terraformersmc.terrestria.surface.builders;

import com.terraformersmc.biolith.api.biomeperimeters.BiomePerimeters;
import com.terraformersmc.biolith.api.surface.BiolithSurfaceBuilder;
import com.terraformersmc.terraform.noise.api.OpenSimplexNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;

public class CalderaSurfaceBuilder extends BiolithSurfaceBuilder {
	private static final OpenSimplexNoise CALDERA_NOISE = new OpenSimplexNoise(27438);

	private static final int RIM_HEIGHT = 128;
	private static final int LAKE_LEVEL = RIM_HEIGHT - 28;

	private final BlockState topMaterial;
	private final BlockState midMaterial;
	private final BlockState lowMaterial;
	private final BlockState beachMaterial;

	public CalderaSurfaceBuilder(BlockState topMaterial, BlockState midMaterial, BlockState lowMaterial, BlockState beachMaterial) {
		this.topMaterial = topMaterial;
		this.midMaterial = midMaterial;
		this.lowMaterial = lowMaterial;
		this.beachMaterial = beachMaterial;
	}

	@Override
	public void generate(MaterialRuleContext ruleContext, NoiseColumn column, RandomSource rand, ChunkAccess chunk, Biome biome, int x, int z, int vHeight) {
		int seaLevel = ruleContext.getSeaLevel();
		int surfaceNoise = (int) (4.6D * CALDERA_NOISE.sample(x * 0.05D, z * 0.05D));

		int inBiomeDistance = BiomePerimeters
			.getOrCreateInstance(biome, 80)
			.getPerimeterDistance(chunk::getBiome, new BlockPos.MutableBlockPos(x, RIM_HEIGHT, z));
		int top;

		// Re-sample vHeight so we match the surface even when we're in or abutting watery biomes.
		//vHeight = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 0xf, z & 0xf);
		// Workaround... unfortunately the heightmap is always -65
		vHeight = TerrestriaSurfaceBuilders.findOceanFloorHeight(column::getBlock, vHeight, ruleContext.getSeaLevel(), chunk.getMinY());

		if (inBiomeDistance <= 16) {
			// Slope (up?) to rim
			top = vHeight + (RIM_HEIGHT + surfaceNoise - vHeight) * inBiomeDistance / 16;
		} else if (inBiomeDistance < 32) {
			// Across the rim
			top = RIM_HEIGHT + surfaceNoise;
		} else if (inBiomeDistance < 48) {
			// Slope down to caldera lake
			top = RIM_HEIGHT + surfaceNoise - 24 * (inBiomeDistance - 32) / 16;
		} else if (inBiomeDistance < 72) {
			// Lake shore down to lake bottom
			if (inBiomeDistance < 49) {
				top = RIM_HEIGHT - 24;
			} else if (inBiomeDistance < 53) {
				top = RIM_HEIGHT - 25;
			} else if (inBiomeDistance < 56) {
				top = RIM_HEIGHT - 26;
			} else if (inBiomeDistance < 58) {
				top = RIM_HEIGHT - 27;
			} else if (inBiomeDistance < 68) {
				top = RIM_HEIGHT - 38 + (68 - inBiomeDistance);
			} else {
				top = RIM_HEIGHT - 39 + surfaceNoise;
			}
		} else {
			// Lake bottom
			top = RIM_HEIGHT - 40 + surfaceNoise;
		}

		// Update the column with our overrides.
		for (int y = 0; y <= Math.max(Math.max(top, vHeight), LAKE_LEVEL); y++) {
			BlockState existingState = column.getBlock(y);
			// Don't mess with the deepslate transition.
			if (existingState != null && existingState.is(Blocks.DEEPSLATE)) {
				continue;
			}

			if (y < top - Math.abs(surfaceNoise)) {
				column.setFluid(y, lowMaterial); // setFluid for solid blocks looks hacky but it work's perfectly lol
			} else if (inBiomeDistance < 56) {
				// terrain
				if (y < top) {
					column.setFluid(y, midMaterial);
				} else if (y == top) {
					if (y < seaLevel - 1) {
						column.setFluid(y, midMaterial);
					} else {
						column.setFluid(y, topMaterial);
					}
				} else {
					if (y < seaLevel) {
						column.setFluid(y, Blocks.WATER.defaultBlockState());
					} // Else air
				}
			} else {
				// lake sand
				if (y <= top) {
					column.setFluid(y, beachMaterial);
				} else if (y < LAKE_LEVEL) {
					column.setFluid(y, Blocks.WATER.defaultBlockState());
				} // Else air
			}
		}
	}
}
