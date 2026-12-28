"""Seeds a LiftLog database file with sample workouts so the charts have data.

Usage: python seed_history.py <path-to-liftlog.db> <today as YYYY-MM-DD>
Test data only; used to check the progress charts on the emulator.
"""
import datetime
import sqlite3
import sys

db_path, today_text = sys.argv[1], sys.argv[2]
today = datetime.date.fromisoformat(today_text)
EPOCH = datetime.date(1970, 1, 1)

con = sqlite3.connect(db_path)
con.execute("PRAGMA foreign_keys = ON")
con.execute("PRAGMA wal_checkpoint(TRUNCATE)")


def exercise_id(name):
    row = con.execute("SELECT id FROM exercise WHERE name = ?", (name,)).fetchone()
    if row is None:
        raise SystemExit(f"exercise not found: {name}")
    return row[0]


bench = exercise_id("Barbell Bench Press")
squat = exercise_id("Barbell Back Squat")

con.execute("DELETE FROM workout")  # cascades to exercises and sets

# 14 workouts, one every 7 days ending 7 days ago; bench every time, squat every other time.
for i in range(14):
    date = today - datetime.timedelta(days=7 * (14 - i))
    day_ms = int(datetime.datetime.combine(date, datetime.time(18, 0)).timestamp() * 1000)
    cur = con.execute(
        "INSERT INTO workout (date, name, startedAt, endedAt, note, routineId) VALUES (?, ?, ?, ?, NULL, NULL)",
        ((date - EPOCH).days, "Push day" if i % 2 == 0 else "Lower body", day_ms, day_ms + 3_600_000),
    )
    workout_id = cur.lastrowid

    def add_exercise(ex_id, position, sets):
        we = con.execute(
            "INSERT INTO workout_exercise (workoutId, exerciseId, position) VALUES (?, ?, ?)",
            (workout_id, ex_id, position),
        ).lastrowid
        for pos, (weight, reps, warmup) in enumerate(sets):
            con.execute(
                "INSERT INTO workout_set (workoutExerciseId, position, weightKg, reps, isWarmup, note, completedAt) "
                "VALUES (?, ?, ?, ?, ?, NULL, ?)",
                (we, pos, weight, reps, 1 if warmup else 0, day_ms + 600_000 + pos * 120_000),
            )

    top = 70.0 + 2.5 * i
    add_exercise(bench, 0, [(40.0, 10, True), (top - 10, 8, False), (top, 5, False), (top, 5, False)])
    if i % 2 == 1:
        sq = 90.0 + 5.0 * (i // 2)
        add_exercise(squat, 1, [(60.0, 8, True), (sq, 5, False), (sq, 5, False)])

con.commit()
con.execute("PRAGMA wal_checkpoint(TRUNCATE)")
count = con.execute("SELECT COUNT(*) FROM workout").fetchone()[0]
sets = con.execute("SELECT COUNT(*) FROM workout_set").fetchone()[0]
print(f"seeded {count} workouts, {sets} sets")
con.close()
