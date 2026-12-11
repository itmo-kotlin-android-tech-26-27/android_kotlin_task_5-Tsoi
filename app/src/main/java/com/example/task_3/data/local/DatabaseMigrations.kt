package com.example.task_3.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE users ADD COLUMN login TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE users ADD COLUMN passwordHash TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE users ADD COLUMN passwordSalt TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                "UPDATE users SET login = CASE WHEN role = 'ADMIN' THEN 'admin_' || id ELSE 'coach_' || id END"
            )
            db.execSQL(
                "UPDATE users SET login = 'admin' WHERE id = (SELECT MIN(id) FROM users WHERE role = 'ADMIN')"
            )
            db.execSQL("CREATE UNIQUE INDEX index_users_login ON users(login)")
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS section_coaches (
            sectionId TEXT NOT NULL, coachId INTEGER NOT NULL, PRIMARY KEY(sectionId, coachId),
            FOREIGN KEY(sectionId) REFERENCES sections(id) ON UPDATE NO ACTION ON DELETE CASCADE,
            FOREIGN KEY(coachId) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE)"""
            )
            db.execSQL("CREATE INDEX index_section_coaches_coachId ON section_coaches(coachId)")
            db.execSQL(
                "INSERT INTO section_coaches(sectionId, coachId) SELECT DISTINCT sectionId, coachId FROM sports_groups"
            )
        }
    }

val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS schedule (
                    id TEXT NOT NULL PRIMARY KEY,
                    groupId TEXT NOT NULL,
                    date INTEGER NOT NULL,
                    startMinutes INTEGER NOT NULL,
                    endMinutes INTEGER NOT NULL,
                    FOREIGN KEY(groupId) REFERENCES sports_groups(id)
                    ON UPDATE NO ACTION ON DELETE CASCADE)"""
            )
            db.execSQL("CREATE UNIQUE INDEX index_schedule_groupId_date ON schedule(groupId, date)")
        }
    }
