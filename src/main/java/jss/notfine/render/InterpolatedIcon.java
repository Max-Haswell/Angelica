package jss.notfine.render;

import com.gtnewhorizons.angelica.rendering.celeritas.SpriteExtension;
import com.gtnewhorizons.angelica.utils.SpritePadding;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Originally created by ganymedes01 for Et Futurum.
 * Ported to NotFine and cleaned up by Roadhog360.
 * @author ganymedes01
 * @author Roadhog360
 */
@SideOnly(Side.CLIENT)
public class InterpolatedIcon extends TextureAtlasSprite {

    private static final Logger LOGGER = LogManager.getLogger(InterpolatedIcon.class);

    protected int[][] interpolatedFrameData;
    private boolean interpolationErrorLogged;

    public InterpolatedIcon(String name) {
        super(name);
    }

    @Override
    public void updateAnimation() {
        super.updateAnimation();
        try {
            updateAnimationInterpolated();
            interpolationErrorLogged = false;
        } catch (RuntimeException e) {
            if (!interpolationErrorLogged) {
                LOGGER.warn("Failed to interpolate animation " + getIconName(), e);
                interpolationErrorLogged = true;
            }
        }
    }

    protected void updateAnimationInterpolated() {
        if (animationMetadata == null || framesTextureData == null || framesTextureData.isEmpty()) {
            return;
        }

        final int metadataFrames = animationMetadata.getFrameCount();
        final int endFrame = metadataFrames == 0 ? framesTextureData.size() : metadataFrames;
        if (endFrame <= 0 || frameCounter < 0 || frameCounter >= endFrame) {
            return;
        }

        final int frameTime = animationMetadata.getFrameTimeSingle(frameCounter);
        if (frameTime <= 0) {
            return;
        }
        final double dn = Math.max(0.0D, Math.min(1.0D, tickCounter / (double) frameTime));
        final double dc = 1.0D - dn;
        final int cFrame = animationMetadata.getFrameIndex(frameCounter);
        final int nFrame = animationMetadata.getFrameIndex((frameCounter + 1) % endFrame);
        if (!isValidFrame(cFrame) || !isValidFrame(nFrame) || cFrame == nFrame) {
            return;
        }

        final int[][] cARGB = framesTextureData.get(cFrame);
        final int[][] nARGB = framesTextureData.get(nFrame);
        if (cARGB == null || nARGB == null || cARGB.length == 0 || cARGB.length != nARGB.length) {
            return;
        }
        for (int i = 0; i < cARGB.length; i++) {
            if (cARGB[i] == null || nARGB[i] == null || cARGB[i].length != nARGB[i].length) {
                return;
            }
        }

        if (interpolatedFrameData == null || interpolatedFrameData.length != cARGB.length) {
            interpolatedFrameData = new int[cARGB.length][];
        }
        for (int i = 0; i < cARGB.length; i++) {
            if (interpolatedFrameData[i] == null || interpolatedFrameData[i].length != cARGB[i].length) {
                interpolatedFrameData[i] = new int[cARGB[i].length];
            }
            for (int j = 0; j < cARGB[i].length; j++) {
                final int c = cARGB[i][j];
                final int n = nARGB[i][j];

                final double ca = (c >>> 24) * dc;
                final int cr = (c >>> 16) & 0xFF;
                final int cg = (c >>> 8) & 0xFF;
                final int cb = c & 0xFF;

                final double na = (n >>> 24) * dn;
                final int nr = (n >>> 16) & 0xFF;
                final int ng = (n >>> 8) & 0xFF;
                final int nb = n & 0xFF;

                final double ad = ca + na;
                final double wc = ad == 0 ? dc : ca / ad;
                final double wn = ad == 0 ? dn : na / ad;

                final int a = (int) Math.round(ad);
                final int r = (int) Math.round(cr * wc + nr * wn);
                final int g = (int) Math.round(cg * wc + ng * wn);
                final int b = (int) Math.round(cb * wc + nb * wn);
                interpolatedFrameData[i][j] = a << 24 | r << 16 | g << 8 | b;
            }
        }

        SpritePadding.uploadPadded(interpolatedFrameData, width, height, originX, originY,
            ((SpriteExtension) this).angelica$getGutterWidth(), false, false);
    }

    private boolean isValidFrame(int frame) {
        return frame >= 0 && frame < framesTextureData.size();
    }
}
