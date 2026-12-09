package com.example.ballsort.domain.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class BallSkin(val unlockLevel: Int) {
    CLASSIC(1),
    CANDY(3),
    GEM(6),
    PLANET(10);

    fun isUnlocked(highestLevel: Int): Boolean = highestLevel >= unlockLevel
}

enum class TubeSkin(val unlockLevel: Int) {
    GLASS(1),
    NEON(4),
    WOOD(8);

    fun isUnlocked(highestLevel: Int): Boolean = highestLevel >= unlockLevel
}
