package com.liftlog.app.domain.model

/** Kinds of personal record tracked per exercise. Persisted by name. */
enum class PersonalRecordType {
    /** Heaviest weight lifted for at least one rep. */
    WEIGHT,

    /** Best estimated one-rep max (Epley). */
    ESTIMATED_ONE_REP_MAX,

    /** Most reps at a specific weight. */
    REPS_AT_WEIGHT,
}
