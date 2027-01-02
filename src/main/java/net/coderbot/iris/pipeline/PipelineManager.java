package net.coderbot.iris.pipeline;

import com.gtnewhorizons.angelica.glsm.GLSMTextures;
import com.gtnewhorizons.angelica.glsm.RenderSystem;
import com.gtnewhorizons.angelica.glsm.profiling.Tracy;
import com.gtnewhorizons.angelica.rendering.celeritas.api.IrisShaderProviderHolder;
import lombok.Getter;
import net.coderbot.iris.Iris;
import net.coderbot.iris.block_rendering.BlockRenderingSettings;
import net.coderbot.iris.celeritas.IrisCeleritasShaderProvider;
import net.coderbot.iris.gl.program.RetainedPrograms;
import net.coderbot.iris.uniforms.SystemTimeUniforms;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public class PipelineManager {

	private final Function<String, WorldRenderingPipeline> pipelineFactory;
	private final Map<String, WorldRenderingPipeline> pipelinesPerDimension = new HashMap<>();
	private WorldRenderingPipeline pipeline = new FixedFunctionWorldRenderingPipeline();
	private String lastPreparedDimension = null;
	private String pendingDimension = null;
	private int pendingDimensionFrames = 0;
	private long shaderSection;
    @Getter
	private int versionCounterForSodiumShaderReload = 0;

	public PipelineManager(Function<String, WorldRenderingPipeline> pipelineFactory) {
		this.pipelineFactory = pipelineFactory;
	}

	public WorldRenderingPipeline preparePipeline(String currentDimension) {
		// Detect dimension change and do full teardown/recreation - but only once the
		// new dimension settles. Some mods flip the reported dimension back and forth
		// per frame (upstream #1870: Mystcraft book previews alternate Overworld/The End
		// in the log while destroying and recreating every pipeline each flip). While
		// the dimension is flip-flopping, keep the per-dimension cache and just switch
		// pipelines below; a genuine dimension change reaches two consecutive frames
		// and destroys the cached pipelines as before, one frame later.
		//
		// The counter below tracks consecutive frames of the same candidate dimension
		// regardless of lastPreparedDimension, and lastPreparedDimension is held on
		// the first (unconfirmed) frame of a candidate change: overwriting it there
		// would make the second stable frame look like a no-op and the teardown
		// would never fire, leaking the cached pipelines of every visited dimension.
		if (currentDimension.equals(pendingDimension)) {
			pendingDimensionFrames++;
		} else {
			pendingDimension = currentDimension;
			pendingDimensionFrames = 1;
		}
		final boolean settledChange = pendingDimensionFrames >= 2
			&& lastPreparedDimension != null
			&& !lastPreparedDimension.equals(currentDimension);
		if (settledChange) {
			Iris.logger.info("Dimension changed from '{}' to '{}', reloading pipeline", lastPreparedDimension, currentDimension);
			pendingDimension = null;
			pendingDimensionFrames = 0;
			destroyPipeline();
		}
		final boolean firstFrameOfCandidateChange = pendingDimensionFrames == 1
			&& lastPreparedDimension != null
			&& !lastPreparedDimension.equals(currentDimension);
		if (!firstFrameOfCandidateChange) {
			lastPreparedDimension = currentDimension;
		}

		if (!pipelinesPerDimension.containsKey(currentDimension)) {
			SystemTimeUniforms.COUNTER.reset();
			SystemTimeUniforms.TIMER.reset();

			Iris.logger.info("Creating pipeline for dimension '{}'", currentDimension);
			pipeline = pipelineFactory.apply(currentDimension);
			pipelinesPerDimension.put(currentDimension, pipeline);
			if (IrisShaderProviderHolder.getProvider() instanceof IrisCeleritasShaderProvider terrain) {
				terrain.prepareTerrainPrograms(pipeline.getCeleritasTerrainPipeline());
			}
			if (Iris.getCurrentPack().isPresent()) RetainedPrograms.afterPipelineBuilt();
			BlockRenderingSettings.INSTANCE.reloadRendererIfRequired();
			RenderSystem.onShaderPackReloaded(pipeline instanceof DeferredWorldRenderingPipeline ? Iris.getCurrentPackName() : "");
			if (Tracy.ENABLED) {
				shaderSection = Tracy.sectionEnter(Tracy.SECTION_SHADERS, "shaders " + Iris.getCurrentPackName() + " / " + currentDimension);
			}
		} else {
			pipeline = pipelinesPerDimension.get(currentDimension);
		}

		return pipeline;
	}

	@Nullable
	public WorldRenderingPipeline getPipelineNullable() {
		return pipeline;
	}

	public Optional<WorldRenderingPipeline> getPipeline() {
		return Optional.ofNullable(pipeline);
	}


	/**
	 * Destroys all the current pipelines.
	 *
	 * <p>This method is <b>EXTREMELY DANGEROUS!</b> It is a huge potential source of hard-to-trace inconsistencies
	 * in program state. You must make sure that you <i>immediately</i> re-prepare the pipeline after destroying
	 * it to prevent the program from falling into an inconsistent state.</p>
	 *
	 * <p>In particular, </p>
	 *
	 * @see <a href="https://github.com/IrisShaders/Iris/issues/1330">this GitHub issue</a>
	 */
	public void destroyPipeline() {
		Tracy.sectionLeave(shaderSection);
		shaderSection = 0L;
		pipelinesPerDimension.forEach((dimensionName, pipeline) -> {
			Iris.logger.info("Destroying pipeline for dimension '{}'", dimensionName);
			resetTextureState();
			pipeline.destroy();
		});
		if (IrisShaderProviderHolder.getProvider() instanceof IrisCeleritasShaderProvider terrain) {
			terrain.deleteShaders();
		}

		pipelinesPerDimension.clear();
		pipeline = null;
		lastPreparedDimension = null;
		pendingDimension = null;
		pendingDimensionFrames = 0;
		versionCounterForSodiumShaderReload++;
		RenderSystem.onShaderPackReloaded("");
	}

	public void discardPipeline(WorldRenderingPipeline unused) {
		resetTextureState();
		unused.destroy();
	}

	private void resetTextureState() {
		// Unbind all textures
		//
		// This is necessary because we don't want destroyed render target textures to remain bound to certain texture
		// units. Vanilla appears to properly rebind all textures as needed, and we do so too, so this does not cause
		// issues elsewhere.
		//
		// Without this code, there will be weird issues when reloading certain shaderpacks.
		for (int i = 0; i < 16; i++) {
            GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0 + i);
			GLSMTextures.glBindTexture(GL11.GL_TEXTURE_2D, 0);
		}

		// Set the active texture unit to unit 0
		//
		// This seems to be what most code expects. It's a sane default in any case.
        GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0);
	}
}
