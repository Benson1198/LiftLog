package com.liftlog.app.domain.model

/**
 * A muscle group an exercise trains: one of the built-in ones ([CHEST], [BACK], ...) or one the
 * user added. Persisted as its [key] text, so never change the key of a built-in group.
 *
 * Built-in keys are the plain upper-case names ("CHEST"); a user group's key is `custom:` followed
 * by the name the user typed, so a user group can never collide with a built-in one.
 */
data class MuscleGroup(val key: String) {
    val isBuiltIn: Boolean get() = !key.startsWith(CUSTOM_PREFIX)

    /** The name the user typed for a user-added group; null for a built-in group. */
    val customName: String? get() = if (isBuiltIn) null else key.removePrefix(CUSTOM_PREFIX)

    companion object {
        private const val CUSTOM_PREFIX = "custom:"

        val CHEST = MuscleGroup("CHEST")
        val BACK = MuscleGroup("BACK")
        val SHOULDERS = MuscleGroup("SHOULDERS")
        val BICEPS = MuscleGroup("BICEPS")
        val TRICEPS = MuscleGroup("TRICEPS")
        val FOREARMS = MuscleGroup("FOREARMS")
        val QUADS = MuscleGroup("QUADS")
        val HAMSTRINGS = MuscleGroup("HAMSTRINGS")
        val GLUTES = MuscleGroup("GLUTES")
        val CALVES = MuscleGroup("CALVES")
        val ABS = MuscleGroup("ABS")
        val FULL_BODY = MuscleGroup("FULL_BODY")
        val CARDIO = MuscleGroup("CARDIO")

        /** The built-in groups, in display order. */
        val entries: List<MuscleGroup> = listOf(
            CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, FOREARMS, QUADS, HAMSTRINGS, GLUTES, CALVES, ABS, FULL_BODY, CARDIO,
        )

        /** A user-added group called [name] (trimmed). */
        fun custom(name: String): MuscleGroup = MuscleGroup(CUSTOM_PREFIX + name.trim())

        /** The group stored as [key], or null if it is neither a built-in key nor a well-formed user group. */
        fun fromKeyOrNull(key: String): MuscleGroup? {
            entries.firstOrNull { it.key == key }?.let { return it }
            val name = key.removePrefix(CUSTOM_PREFIX)
            return if (key.startsWith(CUSTOM_PREFIX) && name.isNotBlank() && name == name.trim()) MuscleGroup(key) else null
        }
    }
}

/** A muscle group with how many exercises it holds, for the group list. */
data class MuscleGroupSummary(
    val group: MuscleGroup,
    val exerciseCount: Int,
)
