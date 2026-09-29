package com.breakthisbone;

import org.jetbrains.annotations.Nullable;

/** Моды, с которыми работает BTB. Все необязательные. */
public enum Integration {
    /** Сам механизм изгибов; приходит вместе с Emotecraft. */
    PLAYER_ANIMATOR("playeranimator", null),
    FIGURA("figura", "figura"),
    WEAVERS_PARADISE("weaversparadise", "weavers");

    public final String modId;
    /** Подпакет в {@code com.breakthisbone.mixin} с миксинами этой интеграции. */
    @Nullable
    final String mixinSubpackage;

    Integration(String modId, @Nullable String mixinSubpackage) {
        this.modId = modId;
        this.mixinSubpackage = mixinSubpackage;
    }

    public boolean isLoaded() {
        return BtbMixinPlugin.isLoaded(this);
    }
}
