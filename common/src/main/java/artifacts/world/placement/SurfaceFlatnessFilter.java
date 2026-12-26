package artifacts.world.placement;

import artifacts.registry.ModPlacementModifierTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

public class SurfaceFlatnessFilter extends PlacementFilter {

    public static final MapCodec<SurfaceFlatnessFilter> CODEC = MapCodec.unit(new SurfaceFlatnessFilter());

    public static SurfaceFlatnessFilter checkSurfaceFlatness() {
        return new SurfaceFlatnessFilter();
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource randomSource, BlockPos origin) {
        BlockGetter level = context.getLevel();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        int matched = 0;
        int remaining = 25;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                remaining--;
                cursor.set(ox + dx, oy, oz + dz);
                if (level.getBlockState(cursor).isAir()) {
                    below.set(ox + dx, oy - 1, oz + dz);
                    if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && ++matched >= 6) {
                        return true;
                    }
                }
                if (matched + remaining < 6) {
                    return false;
                }
            }
        }
        return false;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModPlacementModifierTypes.SURFACE_FLATNESS_FILTER.value();
    }
}
