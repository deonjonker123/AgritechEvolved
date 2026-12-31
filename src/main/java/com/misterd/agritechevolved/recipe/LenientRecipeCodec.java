package com.misterd.agritechevolved.recipe;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import org.slf4j.Logger;

import java.util.function.Supplier;

public final class LenientRecipeCodec {

    private static final Logger LOGGER = LogUtils.getLogger();

    private LenientRecipeCodec() {
    }

    public static <R> MapCodec<R> wrap(MapCodec<R> codec, Supplier<R> fallback) {
        return codec.mapResult(new MapCodec.ResultFunction<R>() {
            @Override
            public <T> DataResult<R> apply(DynamicOps<T> ops, MapLike<T> input, DataResult<R> result) {
                if (result.isSuccess()) return result;
                result.ifError(error -> LOGGER.error("Skipping invalid recipe {}: {}", input, error.message()));
                return DataResult.success(fallback.get());
            }

            @Override
            public <T> RecordBuilder<T> coApply(DynamicOps<T> ops, R input, RecordBuilder<T> builder) {
                return builder;
            }
        });
    }
}
