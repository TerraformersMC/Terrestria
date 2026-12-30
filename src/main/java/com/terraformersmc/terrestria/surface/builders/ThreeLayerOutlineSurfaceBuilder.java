package com.terraformersmc.terrestria.surface.builders;

import com.terraformersmc.biolith.api.surface.BiolithSurfaceBuilder;
import com.terraformersmc.terraform.noise.api.OpenSimplexNoise;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;

public class ThreeLayerOutlineSurfaceBuilder extends BiolithSurfaceBuilder {
	private static final OpenSimplexNoise TLO_NOISE = new OpenSimplexNoise(8675309);

	public static final BlockState STONE = Blocks.STONE.defaultBlockState();

	private final BlockState topMaterial;
	private final BlockState topMiddle;
	private final float middleNoisePoint;
	private final BlockState topOuter;
	private final float outerNoisePoint;
	private final BlockState underMaterial;
	private final BlockState underwaterMaterial;

	public ThreeLayerOutlineSurfaceBuilder(BlockState topMaterial, BlockState topMiddle, float middleNoisePoint, BlockState topOuter, float outerNoisePoint, BlockState underMaterial, BlockState underwaterMaterial) {
		this.topMaterial = topMaterial;
		this.topMiddle = topMiddle;
		this.middleNoisePoint = middleNoisePoint;
		this.topOuter = topOuter;
		this.outerNoisePoint = outerNoisePoint;
		this.underMaterial = underMaterial;
		this.underwaterMaterial = underwaterMaterial;
	}

	@Override
	public void generate(MaterialRuleContext ruleContext, NoiseColumn column, RandomSource rand, ChunkAccess chunk, Biome biome, int x, int z, int vHeight) {
		double noise = TLO_NOISE.sample(x, z);
		int run = -1;

		for (int y = vHeight; y >= 0; --y) {
			BlockState currentState = column.getBlock(y);
			if(currentState == null) continue;

			Block currentBlock = currentState.getBlock();
			++run;

			if (currentBlock == Blocks.WATER) {
				run = -2;
				column.setFluid(y, Blocks.WATER.defaultBlockState()); // TODO: Check if setFluid is some nasty bs or reasonable
			} else if (currentBlock == Blocks.AIR) {
				run = -1;
				//column.setFluid(y, Blocks.AIR.defaultBlockState());
			} else if (currentBlock == Blocks.STONE) {
				BlockState stateToSet;
				if (run == 0) {
					stateToSet = topMaterial;
					if (noise > middleNoisePoint) {
						stateToSet = topMiddle;
					}
					if (noise > outerNoisePoint) {
						stateToSet = topOuter;
					}
				} else if (run == -1) {
					run = 1;
					stateToSet = underwaterMaterial;
				} else if (run < 5) {
					stateToSet = underMaterial;
				} else {
					stateToSet = STONE;
				}
				column.setFluid(y, stateToSet);
			}
		}
	}
}
