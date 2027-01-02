package net.coderbot.iris.pipeline;

import com.gtnewhorizons.angelica.glsm.GLCoreTest;
import com.gtnewhorizons.angelica.rendering.celeritas.api.IrisShaderProvider;
import com.gtnewhorizons.angelica.rendering.celeritas.api.IrisShaderProviderHolder;
import net.coderbot.iris.celeritas.IrisCeleritasShaderProvider;
import net.coderbot.iris.block_rendering.BlockRenderingSettings;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@GLCoreTest
class PipelineManagerDimensionFlipTest {

    @Test
    void flipFloppingDimensionKeepsCachedPipelines() {
        // Upstream #1870: Mystcraft book previews flip the reported dimension every
        // frame. Pipelines must be switched from the per-dimension cache instead of
        // destroying and recreating everything on each flip.
        final Map<String, Integer> creations = new HashMap<>();
        final Map<String, WorldRenderingPipeline> byDimension = new HashMap<>();
        final PipelineManager manager = new PipelineManager(dimension -> {
            creations.merge(dimension, 1, Integer::sum);
            final WorldRenderingPipeline pipeline = mock(WorldRenderingPipeline.class);
            byDimension.put(dimension, pipeline);
            return pipeline;
        });

        final IrisShaderProvider savedProvider = IrisShaderProviderHolder.getProvider();
        IrisShaderProviderHolder.setProvider(mock(IrisCeleritasShaderProvider.class));
        BlockRenderingSettings.INSTANCE.clearReloadRequired();
        final java.util.List<WorldRenderingPipeline> returned;
        try {
            returned = java.util.List.of(
                manager.preparePipeline("Overworld"),
                manager.preparePipeline("The End"),
                manager.preparePipeline("Overworld"),
                manager.preparePipeline("The End"),
                manager.preparePipeline("Overworld"));
        } finally {
            IrisShaderProviderHolder.setProvider(savedProvider);
        }

        assertEquals(java.util.List.of(
            byDimension.get("Overworld"), byDimension.get("The End"),
            byDimension.get("Overworld"), byDimension.get("The End"),
            byDimension.get("Overworld")), returned, "preparePipeline switches between the cached per-dimension pipelines");
        assertEquals(Map.of("Overworld", 1, "The End", 1), creations, "each dimension pipeline is created once and then reused");
        byDimension.values().forEach(pipeline -> verify(pipeline, never()).destroy());
    }

    @Test
    void settledDimensionChangeTearsDownCachedPipelinesOnce() {
        // Устоявшаяся смена измерения (новое измерение два кадра подряд) должна
        // один раз уничтожить кэшированные пайплайны, а не копить их на каждое
        // посещённое измерение. Чередование измерений teardown не вызывает.
        final Map<String, Integer> creations = new HashMap<>();
        final Map<String, WorldRenderingPipeline> byDimension = new HashMap<>();
        final PipelineManager manager = new PipelineManager(dimension -> {
            creations.merge(dimension, 1, Integer::sum);
            final WorldRenderingPipeline pipeline = mock(WorldRenderingPipeline.class);
            byDimension.put(dimension, pipeline);
            return pipeline;
        });

        final IrisShaderProvider savedProvider = IrisShaderProviderHolder.getProvider();
        IrisShaderProviderHolder.setProvider(mock(IrisCeleritasShaderProvider.class));
        BlockRenderingSettings.INSTANCE.clearReloadRequired();
        try {
            manager.preparePipeline("Overworld");
            manager.preparePipeline("The End"); // неконфирмованный кадр: без teardown
            final WorldRenderingPipeline firstEndPipeline = manager.getPipelineNullable();
            manager.preparePipeline("The End"); // устоялось: один teardown
            manager.preparePipeline("The End"); // стабильно: без нового teardown

            assertEquals(Map.of("Overworld", 1, "The End", 2), creations, "the settled change recreates the new dimension's pipeline after the teardown");
            verify(byDimension.get("Overworld"), times(1)).destroy();
            verify(firstEndPipeline, times(1)).destroy();
            final WorldRenderingPipeline served = manager.getPipelineNullable();
            assertEquals(byDimension.get("The End"), served, "the served pipeline is the freshly created one");
            assertNotSame(firstEndPipeline, served, "the stale pipeline is not served after the teardown");
        } finally {
            IrisShaderProviderHolder.setProvider(savedProvider);
        }
    }
}
