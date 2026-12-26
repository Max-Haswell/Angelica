package com.gtnewhorizons.angelica.mixins.interfaces;

import com.gtnewhorizons.angelica.utils.AnimationMode;

@SuppressWarnings("unused")
public interface IPatchedTextureAtlasSprite {
    void angelica$markNeedsAnimationUpdate();
    boolean angelica$needsAnimationUpdate();
    void angelica$unmarkNeedsAnimationUpdate();
    boolean angelica$tickAnimation(AnimationMode mode);
}
