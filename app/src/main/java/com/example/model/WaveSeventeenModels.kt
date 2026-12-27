package com.example.model

enum class CareerUnlockFilter(val label: String) {
    ALL("ALL"),
    UNLOCKED("UNLOCKED"),
    LOCKED("LOCKED")
}

fun filterMilestonesByUnlock(
    specs: List<MilestoneSpec>,
    filter: CareerUnlockFilter
): List<MilestoneSpec> = when (filter) {
    CareerUnlockFilter.ALL -> specs
    CareerUnlockFilter.UNLOCKED -> specs.filter { it.unlocked }
    CareerUnlockFilter.LOCKED -> specs.filter { !it.unlocked }
}

fun <T> filterCodexItemsByUnlock(
    items: List<T>,
    filter: CareerUnlockFilter,
    isUnlocked: (T) -> Boolean
): List<T> = when (filter) {
    CareerUnlockFilter.ALL -> items
    CareerUnlockFilter.UNLOCKED -> items.filter(isUnlocked)
    CareerUnlockFilter.LOCKED -> items.filterNot(isUnlocked)
}

fun isDefaultFighterLook(
    customization: PlayerCustomization,
    fighterId: String
): Boolean = customization.skinFor(fighterId) == FighterSkinId.ORIGINAL &&
    customization.vfxHue == VfxHueId.FIGHTER_DEFAULT &&
    customization.stageMood == StageMoodId.DEFAULT

fun resetFighterLook(
    customization: PlayerCustomization,
    fighterId: String,
    nowMillis: Long
): PlayerCustomization = customization
    .withFighterSkin(fighterId, FighterSkinId.ORIGINAL, nowMillis)
    .copy(
        vfxHue = VfxHueId.FIGHTER_DEFAULT,
        stageMood = StageMoodId.DEFAULT,
        updatedAtMillis = nowMillis
    )

fun countOverriddenBindings(
    bindings: ControlBindings,
    profile: BindingProfile
): Int {
    val effective = bindings.effectiveMap(profile)
    val defaults = ControlBindings.defaultCodes(profile)
    return BindableAction.entries.count { action ->
        (effective[action] ?: defaults.getValue(action)) != defaults[action]
    }
}
