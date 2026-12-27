package com.gtnewhorizons.angelica.render;

import com.gtnewhorizons.angelica.glsm.GLSMBlend;
import com.gtnewhorizons.angelica.glsm.GLSMBuffers;
import com.gtnewhorizons.angelica.glsm.GLSMDepthStencilAlpha;
import com.gtnewhorizons.angelica.glsm.GLSMDraws;
import com.gtnewhorizons.angelica.glsm.GLSMFramebuffer;
import com.gtnewhorizons.angelica.glsm.GLSMPrograms;
import com.gtnewhorizons.angelica.glsm.GLSMRasterizer;
import com.gtnewhorizons.angelica.glsm.GLSMTextures;
import com.gtnewhorizons.angelica.glsm.GLSMVertexInput;
import static com.gtnewhorizons.angelica.glsm.backend.BackendManager.RENDER_BACKEND;
import com.gtnewhorizons.angelica.client.rendering.GlUniformFloat2v;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.embeddedt.embeddium.impl.gl.shader.GlProgram;
import org.embeddedt.embeddium.impl.gl.shader.GlShader;
import org.embeddedt.embeddium.impl.gl.shader.ShaderBindingContext;
import org.embeddedt.embeddium.impl.gl.shader.ShaderConstants;
import org.embeddedt.embeddium.impl.gl.shader.ShaderType;
import org.embeddedt.embeddium.impl.gl.shader.uniform.GlUniformFloat;
import org.embeddedt.embeddium.impl.gl.shader.uniform.GlUniformMatrix4f;
import org.embeddedt.embeddium.impl.render.shader.ShaderLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;

import java.util.function.Function;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * Replaces the vanilla main menu panorama renderer with modern opengl.  Significant reduction in draw calls.
 */
public class PanoramaRenderer {

    private static final int FBO_SIZE = 256;
    private static final int PANORAMA_GRID = 8;
    private static final float BLUR_RADIUS = 3.0f;

    private static final int VERTEX_STRIDE = 24;
    private static final int VERTS_PER_FACE = PANORAMA_GRID * PANORAMA_GRID * 4;
    private static final int INDICES_PER_FACE = PANORAMA_GRID * PANORAMA_GRID * 6;

    private static PanoramaRenderer instance;

    private int fboA, fboB, texA, texB, cubeVao, cubeVbo, cubeIbo, quadVao, quadVbo, quadIbo;
    private GlProgram<CubeUniforms> cubeProgram;
    private GlProgram<BlurUniforms> blurProgram;
    private GlProgram<BlitUniforms> blitProgram;
    private boolean initialized;

    private static final Logger LOGGER = LogManager.getLogger("Angelica");

    private boolean diagCubeDone;
    private boolean diagFinalDone;
    private boolean diagScreenDone;
    private boolean diagStateDone;
    private boolean diagFaceDone;

    private final Matrix4f mvpScratch = new Matrix4f();
    private final Matrix4f projScratch = new Matrix4f();
    private final Matrix4f baseMVScratch = new Matrix4f();

    // Pre-computed face rotation matrices
    private static final Matrix4f[] FACE_ROTATIONS = new Matrix4f[6];

    static {
        FACE_ROTATIONS[0] = new Matrix4f();
        FACE_ROTATIONS[1] = new Matrix4f().rotateY((float) Math.toRadians(90.0));
        FACE_ROTATIONS[2] = new Matrix4f().rotateY((float) Math.toRadians(180.0));
        FACE_ROTATIONS[3] = new Matrix4f().rotateY((float) Math.toRadians(-90.0));
        FACE_ROTATIONS[4] = new Matrix4f().rotateX((float) Math.toRadians(90.0));
        FACE_ROTATIONS[5] = new Matrix4f().rotateX((float) Math.toRadians(-90.0));
    }

    public static PanoramaRenderer getInstance() {
        if (instance == null) {
            instance = new PanoramaRenderer();
        }
        return instance;
    }

    private void init() {
        if (initialized) return;
        initialized = true;

        texA = createTexture();
        texB = createTexture();
        fboA = createFbo(texA);
        fboB = createFbo(texB);

        buildCubeGeometry();
        buildQuadGeometry();
        initShaders();
    }

    private void initShaders() {
        cubeProgram = loadProgram("angelica:panorama_cube", "angelica:panorama_cube", "angelica:panorama_cube", CubeUniforms::new);
        blitProgram = loadProgram("angelica:panorama_blit", "angelica:panorama_screen", "angelica:panorama_blit", BlitUniforms::new);
        blurProgram = loadProgram("angelica:panorama_blur", "angelica:panorama_screen", "angelica:panorama_blur", BlurUniforms::new);
        blurProgram.bind();
        blurProgram.getInterface().radius.setFloat(BLUR_RADIUS);
        blurProgram.unbind();
        GLSMPrograms.glUseProgram(0);
    }

    public static <T> GlProgram<T> loadProgram(String name, String vertBase, String fragBase, Function<ShaderBindingContext, T> factory) {
        return loadProgram(name, vertBase, fragBase, ShaderConstants.EMPTY, factory);
    }

    public static <T> GlProgram<T> loadProgram(String name, String vertBase, String fragBase, ShaderConstants fragConstants, Function<ShaderBindingContext, T> factory) {
        final GlShader vert = ShaderLoader.loadShader(ShaderType.VERTEX, vertBase + ".vert", ShaderConstants.EMPTY);
        final GlShader frag = ShaderLoader.loadShader(ShaderType.FRAGMENT, fragBase + ".frag", fragConstants);
        try {
            final GlProgram<T> program = GlProgram.builder(name).attachShader(vert).attachShader(frag).link(factory);
            program.bind();
            GLSMPrograms.glUniform1i(GLSMPrograms.glGetUniformLocation(program.handle(), "u_Texture"), 0);
            program.unbind();
            GLSMPrograms.glUseProgram(0);
            return program;
        } finally {
            vert.delete();
            frag.delete();
        }
    }

    private void buildCubeGeometry() {
        final int grid = PANORAMA_GRID;
        final int numPasses = grid * grid;

        final FloatBuffer vbuf = ByteBuffer.allocateDirect(VERTS_PER_FACE * VERTEX_STRIDE).order(ByteOrder.nativeOrder()).asFloatBuffer();

        for (int k = 0; k < numPasses; k++) {
            final float tx = ((float) (k % grid) / grid - 0.5f) / 64.0f;
            final float ty = ((float) (k / grid) / grid - 0.5f) / 64.0f;
            final float alpha = 1.0f / (k + 1);

            vbuf.put(-1.0f + tx).put(-1.0f + ty).put(1.0f).put(0.0f).put(0.0f).put(alpha);
            vbuf.put(1.0f + tx).put(-1.0f + ty).put(1.0f).put(1.0f).put(0.0f).put(alpha);
            vbuf.put(1.0f + tx).put(1.0f + ty).put(1.0f).put(1.0f).put(1.0f).put(alpha);
            vbuf.put(-1.0f + tx).put(1.0f + ty).put(1.0f).put(0.0f).put(1.0f).put(alpha);
        }
        vbuf.flip();

        final ShortBuffer ibuf = ByteBuffer.allocateDirect(INDICES_PER_FACE * 2).order(ByteOrder.nativeOrder()).asShortBuffer();

        for (int k = 0; k < numPasses; k++) {
            final int base = k * 4;
            ibuf.put((short) base).put((short) (base + 1)).put((short) (base + 2));
            ibuf.put((short) base).put((short) (base + 2)).put((short) (base + 3));
        }
        ibuf.flip();

        cubeVao = GLSMVertexInput.glGenVertexArrays();
        GLSMVertexInput.glBindVertexArray(cubeVao);

        cubeVbo = GLSMBuffers.glGenBuffers();
        GLSMBuffers.glBindBuffer(GL15.GL_ARRAY_BUFFER, cubeVbo);
        GLSMBuffers.glBufferData(GL15.GL_ARRAY_BUFFER, vbuf, GL15.GL_STATIC_DRAW);

        GLSMVertexInput.glEnableVertexAttribArray(0);
        GLSMVertexInput.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, VERTEX_STRIDE, 0);
        GLSMVertexInput.glEnableVertexAttribArray(1);
        GLSMVertexInput.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, VERTEX_STRIDE, 12);
        GLSMVertexInput.glEnableVertexAttribArray(2);
        GLSMVertexInput.glVertexAttribPointer(2, 1, GL11.GL_FLOAT, false, VERTEX_STRIDE, 20);

        cubeIbo = GLSMBuffers.glGenBuffers();
        GLSMBuffers.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, cubeIbo);
        GLSMBuffers.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, ibuf, GL15.GL_STATIC_DRAW);

        GLSMVertexInput.glBindVertexArray(0);
    }

    private void buildQuadGeometry() {
        final FloatBuffer vbuf = ByteBuffer.allocateDirect(4 * 5 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        vbuf.put(-1.0f).put(-1.0f).put(0.0f).put(0.0f).put(0.0f);
        vbuf.put(1.0f).put(-1.0f).put(0.0f).put(1.0f).put(0.0f);
        vbuf.put(1.0f).put(1.0f).put(0.0f).put(1.0f).put(1.0f);
        vbuf.put(-1.0f).put(1.0f).put(0.0f).put(0.0f).put(1.0f);
        vbuf.flip();

        final ShortBuffer ibuf = ByteBuffer.allocateDirect(6 * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        ibuf.put((short) 0).put((short) 1).put((short) 2).put((short) 0).put((short) 2).put((short) 3);
        ibuf.flip();

        quadVao = GLSMVertexInput.glGenVertexArrays();
        GLSMVertexInput.glBindVertexArray(quadVao);

        quadVbo = GLSMBuffers.glGenBuffers();
        GLSMBuffers.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadVbo);
        GLSMBuffers.glBufferData(GL15.GL_ARRAY_BUFFER, vbuf, GL15.GL_STATIC_DRAW);

        GLSMVertexInput.glEnableVertexAttribArray(0);
        GLSMVertexInput.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 20, 0);
        GLSMVertexInput.glEnableVertexAttribArray(1);
        GLSMVertexInput.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 20, 12);

        quadIbo = GLSMBuffers.glGenBuffers();
        GLSMBuffers.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, quadIbo);
        GLSMBuffers.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, ibuf, GL15.GL_STATIC_DRAW);

        GLSMVertexInput.glBindVertexArray(0);
    }

    private static int createTexture() {
        final int tex = GLSMTextures.glGenTextures();
        GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, tex);
        GLSMTextures.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, FBO_SIZE, FBO_SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GLSMTextures.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GLSMTextures.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GLSMTextures.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GLSMTextures.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, 0);
        return tex;
    }

    private static int createFbo(int colorTex) {
        final int fbo = GLSMFramebuffer.glGenFramebuffers();
        GLSMFramebuffer.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GLSMFramebuffer.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, colorTex, 0);
        final int status = GLSMFramebuffer.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new RuntimeException("Panorama FBO incomplete: 0x" + Integer.toHexString(status));
        }
        GLSMFramebuffer.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return fbo;
    }

    public void destroy() {
        if (!initialized) return;
        initialized = false;
        if (fboA != 0) {
            GLSMFramebuffer.glDeleteFramebuffers(fboA);
            fboA = 0;
        }
        if (fboB != 0) {
            GLSMFramebuffer.glDeleteFramebuffers(fboB);
            fboB = 0;
        }
        if (texA != 0) {
            GLSMTextures.glDeleteTextures(texA);
            texA = 0;
        }
        if (texB != 0) {
            GLSMTextures.glDeleteTextures(texB);
            texB = 0;
        }
        if (cubeVao != 0) {
            GLSMVertexInput.glDeleteVertexArrays(cubeVao);
            cubeVao = 0;
        }
        if (cubeVbo != 0) {
            GLSMBuffers.glDeleteBuffers(cubeVbo);
            cubeVbo = 0;
        }
        if (cubeIbo != 0) {
            GLSMBuffers.glDeleteBuffers(cubeIbo);
            cubeIbo = 0;
        }
        if (quadVao != 0) {
            GLSMVertexInput.glDeleteVertexArrays(quadVao);
            quadVao = 0;
        }
        if (quadVbo != 0) {
            GLSMBuffers.glDeleteBuffers(quadVbo);
            quadVbo = 0;
        }
        if (quadIbo != 0) {
            GLSMBuffers.glDeleteBuffers(quadIbo);
            quadIbo = 0;
        }
        if (cubeProgram != null) {
            cubeProgram.delete();
            cubeProgram = null;
        }
        if (blurProgram != null) {
            blurProgram.delete();
            blurProgram = null;
        }
        if (blitProgram != null) {
            blitProgram.delete();
            blitProgram = null;
        }
    }

    public void renderSkybox(int panoramaTimer, float partialTicks, ResourceLocation[] panoramaPaths, Minecraft mc, int screenWidth, int screenHeight, float zLevel) {
        init();

        GLSMBlend.glColorMask(true, true, true, true);
        GLSMRasterizer.disableCull();
        GLSMRasterizer.disableScissorTest();
        GLSMDepthStencilAlpha.disableDepthTest();

        mc.getFramebuffer().unbindFramebuffer();
        GLSMRasterizer.glViewport(0, 0, FBO_SIZE, FBO_SIZE);
        forceBindFbo(fboA);
        GLSMBlend.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        GLSMFramebuffer.glClear(GL11.GL_COLOR_BUFFER_BIT);

        drawCubeFaces(panoramaTimer, partialTicks, panoramaPaths, mc);

        if (!diagCubeDone) {
            diagCubeDone = true;
            logFboSample("afterCube");
        }

        GLSMBlend.disableBlend();
        blurProgram.bind();
        bindProgramForDraw(blurProgram);
        forceBindVao(quadVao);
        GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0);

        final BlurUniforms bu = blurProgram.getInterface();

        forceBindFbo(fboB);
        GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, texA);
        bu.direction.set(1.0f / FBO_SIZE, 0.0f);
        GLSMDraws.glDrawElements(GL11.GL_TRIANGLES, 6, GL11.GL_UNSIGNED_SHORT, 0);

        forceBindFbo(fboA);
        GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, texB);
        bu.direction.set(0.0f, 1.0f / FBO_SIZE);
        GLSMDraws.glDrawElements(GL11.GL_TRIANGLES, 6, GL11.GL_UNSIGNED_SHORT, 0);

        if (!diagFinalDone) {
            diagFinalDone = true;
            logFboSample("afterBlur");
        }

        GLSMFramebuffer.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        mc.getFramebuffer().bindFramebuffer(true);
        GLSMRasterizer.glViewport(0, 0, mc.displayWidth, mc.displayHeight);

        blitProgram.bind();
        bindProgramForDraw(blitProgram);
        GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, texA);

        final float f1 = screenWidth > screenHeight ? 120.0F / screenWidth : 120.0F / screenHeight;
        blitProgram.getInterface().scaleV.setFloat(screenHeight * f1 / 256.0F);
        blitProgram.getInterface().scaleU.setFloat(screenWidth * f1 / 256.0F);
        GLSMDraws.glDrawElements(GL11.GL_TRIANGLES, 6, GL11.GL_UNSIGNED_SHORT, 0);

        GLSMVertexInput.glBindVertexArray(0);
        blitProgram.unbind();
        // Embeddium unbinds on the backend only; keep GLSM tracking in sync so FFP emulation resumes for vanilla draws
        GLSMPrograms.glUseProgram(0);

        if (diagFinalDone && !diagScreenDone) {
            diagScreenDone = true;
            logScreenSample(mc);
        }

        GLSMDepthStencilAlpha.disableDepthTest();
        GLSMRasterizer.disableCull();
        GLSMBlend.enableBlend();
        GLSMTextures.enableTexture();
    }

    private static void forceSamplerZero(GlProgram<?> program) {
        GLSMPrograms.glUniform1i(GLSMPrograms.glGetUniformLocation(program.handle(), "u_Texture"), 0);
    }

    private static void bindProgramForDraw(GlProgram<?> program) {
        // Embeddium binds programs through its own RenderSystem, bypassing GLSM tracking; force the
        // tracked active program as well so GLSMDraws' FFP emulation does not hijack the draw.
        GLSMPrograms.glUseProgram(program.handle());
        forceSamplerZero(program);
    }

    private static void forceBindVao(int vao) {
        // GLSM skips backend binds it believes are already in effect; binding 0 first guarantees
        // the target bind reaches the backend even if tracking desynced from the backend.
        GLSMVertexInput.glBindVertexArray(0);
        GLSMVertexInput.glBindVertexArray(vao);
    }

    private static void forceBindFbo(int fbo) {
        GLSMFramebuffer.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GLSMFramebuffer.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
    }

    private void logStateSnapshot(int faceTexId) {
        try {
            LOGGER.info("[PanoramaDiag] state beforeFirstCubeDraw believed{drawFB={}, vao={}, prog={}, tex0={}} backend{drawFB={}, vao={}, prog={}, tex0={}} cubeProg={} fboA={} faceTex={}",
                GLSMFramebuffer.getDrawFramebuffer(),
                GLSMVertexInput.getBoundVAO(),
                GLSMPrograms.getActiveProgram(),
                GLSMTextures.getTextures().getTextureUnitBindings(0).getBinding(),
                RENDER_BACKEND.getInteger(GL30.GL_FRAMEBUFFER_BINDING),
                RENDER_BACKEND.getInteger(GL30.GL_VERTEX_ARRAY_BINDING),
                RENDER_BACKEND.getInteger(GL20.GL_CURRENT_PROGRAM),
                RENDER_BACKEND.getInteger(GL11.GL_TEXTURE_BINDING_2D),
                cubeProgram.handle(),
                fboA,
                faceTexId);
        } catch (Throwable t) {
            LOGGER.warn("[PanoramaDiag] state snapshot failed", t);
        }
    }

    // One-time readback diagnostics (first frame only) to localize panorama pipeline failures.
    private void logFboSample(String stage) {
        try {
            final ByteBuffer buf = BufferUtils.createByteBuffer(FBO_SIZE * FBO_SIZE * 4);
            GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, texA);
            GLSMTextures.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            LOGGER.info("[PanoramaDiag] {} texA topCentre={} centre={} bottomCentre={}",
                stage,
                texel(buf, FBO_SIZE, FBO_SIZE / 2, FBO_SIZE - 8),
                texel(buf, FBO_SIZE, FBO_SIZE / 2, FBO_SIZE / 2),
                texel(buf, FBO_SIZE, FBO_SIZE / 2, 8));
        } catch (Throwable t) {
            LOGGER.warn("[PanoramaDiag] {} sample failed", stage, t);
        }
    }

    private void logScreenSample(Minecraft mc) {
        try {
            final int w = mc.getFramebuffer().framebufferWidth;
            final int h = mc.getFramebuffer().framebufferHeight;
            if (w <= 0 || h <= 0) return;
            final ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
            GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, mc.getFramebuffer().framebufferTexture);
            GLSMTextures.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            LOGGER.info("[PanoramaDiag] afterBlit screen centre={} topCentre={}",
                texel(buf, w, w / 2, h / 2),
                texel(buf, w, w / 2, h - 8));
            GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, texA);
        } catch (Throwable t) {
            LOGGER.warn("[PanoramaDiag] afterBlit sample failed", t);
        }
    }

    private static String texel(ByteBuffer buf, int width, int x, int y) {
        final int i = (y * width + x) * 4;
        if (i < 0 || i + 3 >= buf.capacity()) return "oob";
        return String.format("#%02X%02X%02X/%d", buf.get(i) & 0xFF, buf.get(i + 1) & 0xFF, buf.get(i + 2) & 0xFF, buf.get(i + 3) & 0xFF);
    }

    private void drawCubeFaces(int panoramaTimer, float partialTicks, ResourceLocation[] panoramaPaths, Minecraft mc) {
        final float pitch = MathHelper.sin(((float) panoramaTimer + partialTicks) / 400.0F) * 25.0F + 20.0F;
        final float yaw = -((float) panoramaTimer + partialTicks) * 0.1F;

        final Matrix4f base = baseMVScratch.identity().rotateX((float) Math.toRadians(180.0)).rotateZ((float) Math.toRadians(90.0))
                .rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(yaw));

        final Matrix4f proj = projScratch.setPerspective((float) Math.toRadians(120.0), 1.0f, 0.05f, 10.0f);

        GLSMBlend.enableBlend();
        GLSMBlend.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GLSMDepthStencilAlpha.glDepthMask(false);

        cubeProgram.bind();
        bindProgramForDraw(cubeProgram);
        forceBindVao(cubeVao);
        GLSMTextures.glActiveTexture(GL13.GL_TEXTURE0);

        final CubeUniforms cu = cubeProgram.getInterface();

        for (int face = 0; face < 6; face++) {
            proj.mul(base, mvpScratch).mul(FACE_ROTATIONS[face]);
            cu.mvp.set(mvpScratch);

            // Bind through GLSM directly instead of TextureManager.bindTexture: the latter goes through
            // TextureUtil's own bound-texture cache, which can skip the GLSM bind while the backend
            // holds a different texture (e.g. an FBO texture bound by the blur/blit passes), leaving
            // the cube program sampling the wrong texture.
            // TextureManager.getTexture returns null for not-yet-loaded textures (bindTexture is what loads them)
            ITextureObject faceTexture = mc.getTextureManager().getTexture(panoramaPaths[face]);
            if (faceTexture == null) {
                faceTexture = new SimpleTexture(panoramaPaths[face]);
                mc.getTextureManager().loadTexture(panoramaPaths[face], faceTexture);
            }
            GLSMTextures.bindTextureInternal(GL11.GL_TEXTURE_2D, faceTexture.getGlTextureId());

            if (!diagStateDone && face == 0) {
                diagStateDone = true;
                logStateSnapshot(faceTexture.getGlTextureId());
            }

            GLSMDraws.glDrawElements(GL11.GL_TRIANGLES, INDICES_PER_FACE, GL11.GL_UNSIGNED_SHORT, 0);

            if (!diagFaceDone && face == 0) {
                diagFaceDone = true;
                logFboSample("afterFace0");
            }
        }

        GLSMVertexInput.glBindVertexArray(0);
        cubeProgram.unbind();
        // Embeddium unbinds on the backend only; keep GLSM tracking in sync so FFP emulation resumes for vanilla draws
        GLSMPrograms.glUseProgram(0);
        GLSMDepthStencilAlpha.glDepthMask(true);
    }


    private static class CubeUniforms {
        final GlUniformMatrix4f mvp;

        CubeUniforms(ShaderBindingContext ctx) {
            mvp = ctx.bindUniform("u_MVP", GlUniformMatrix4f::new);
        }
    }

    private static class BlurUniforms {
        final GlUniformFloat2v direction;
        final GlUniformFloat radius;

        BlurUniforms(ShaderBindingContext ctx) {
            direction = ctx.bindUniform("u_Direction", GlUniformFloat2v::new);
            radius = ctx.bindUniform("u_Radius", GlUniformFloat::new);
        }
    }

    private static class BlitUniforms {
        final GlUniformFloat scaleV;
        final GlUniformFloat scaleU;

        BlitUniforms(ShaderBindingContext ctx) {
            scaleV = ctx.bindUniform("u_ScaleV", GlUniformFloat::new);
            scaleU = ctx.bindUniform("u_ScaleU", GlUniformFloat::new);
        }
    }
}
