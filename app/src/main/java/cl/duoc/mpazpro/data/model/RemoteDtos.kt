package cl.duoc.mpazpro.data.model

import cl.duoc.mpazpro.model.*

/** DTO de unidad didáctica para comunicación con el microservicio Spring Boot. */
data class UnitDto(
    val id: Int,
    val subject: String,
    val title: String,
    val objectiveCode: String,
    val objective: String,
    val explanation: String,
    val example: String,
    val question: String,
    val choices: List<String>,
    val correctChoice: Int,
    val imagePath: String = "",
    val status: String = "BORRADOR"
) {
    fun toDomain(): DidacticUnit = DidacticUnit(
        id = id,
        subject = Subject.entries.firstOrNull { it.name == subject } ?: Subject.LENGUAJE,
        title = title,
        objectiveCode = objectiveCode,
        objective = objective,
        explanation = explanation,
        example = example,
        question = question,
        choices = if (choices.size == 4) choices else List(4) { choices.getOrElse(it) { "" } },
        correctChoice = correctChoice.coerceIn(0, 3),
        imagePath = imagePath,
        status = UnitStatus.entries.firstOrNull { it.name == status } ?: UnitStatus.BORRADOR
    )

    companion object {
        fun fromDomain(unit: DidacticUnit) = UnitDto(
            id = unit.id,
            subject = unit.subject.name,
            title = unit.title,
            objectiveCode = unit.objectiveCode,
            objective = unit.objective,
            explanation = unit.explanation,
            example = unit.example,
            question = unit.question,
            choices = unit.choices,
            correctChoice = unit.correctChoice,
            imagePath = unit.imagePath,
            status = unit.status.name
        )
    }
}

data class StatusPatchRequest(val status: String)

data class AssignmentDto(
    val unitId: Int,
    val maxAttempts: Int,
    val assigned: Boolean,
    val startDate: String = "",
    val endDate: String = ""
) {
    fun toDomain() = Assignment(unitId, maxAttempts, assigned, startDate, endDate)

    companion object {
        fun fromDomain(a: Assignment) = AssignmentDto(a.unitId, a.maxAttempts, a.assigned, a.startDate, a.endDate)
    }
}

data class AttemptRequest(val choice: Int, val correct: Boolean)

data class ProgressDto(
    val unitId: Int,
    val read: Boolean,
    val attempts: Int,
    val correctCount: Int,
    val lastChoice: Int,
    val lastEpoch: Long,
    val history: String = ""
) {
    fun toDomain(): Progress {
        val records = history.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) null else {
                val ts = parts[0].toLongOrNull()
                val ch = parts[1].toIntOrNull()
                if (ts != null && ch != null && ch in 0..3) AttemptRecord(ts, ch) else null
            }
        }
        return Progress(unitId, read, attempts, correctCount, lastChoice, lastEpoch, records)
    }
}

data class TeacherNoteDto(val unitId: Int, val note: String)

data class NoteRequest(val note: String)
