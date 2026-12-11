package com.example.task_3.data.local

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class TrainingWithAttendance(
    @Embedded val training: TrainingEntity,
    @Relation(parentColumn = "id", entityColumn = "trainingId")
    val attendance: List<AttendanceEntity>,
)

data class GroupWithDetails(
    @Embedded val group: GroupEntity,
    @Relation(parentColumn = "coachId", entityColumn = "id") val coach: UserEntity,
    @Relation(parentColumn = "id", entityColumn = "groupId") val students: List<StudentEntity>,
    @Relation(parentColumn = "id", entityColumn = "groupId", entity = TrainingEntity::class)
    val trainings: List<TrainingWithAttendance>,
    @Relation(parentColumn = "id", entityColumn = "groupId") val schedule: List<ScheduleEntity>,
)

data class SectionWithGroups(
    @Embedded val section: SectionEntity,
    @Relation(parentColumn = "id", entityColumn = "sectionId", entity = GroupEntity::class)
    val groups: List<GroupWithDetails>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy =
            Junction(
                value = SectionCoachEntity::class,
                parentColumn = "sectionId",
                entityColumn = "coachId",
            ),
    )
    val coaches: List<UserEntity>,
)
