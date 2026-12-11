package hr.tlakopis.core

sealed interface ValidationIssue {
    /** Greška – mjerenje se ne može spremiti. */
    sealed interface Error : ValidationIssue
    /** Upozorenje – korisnik može potvrditi i ipak spremiti. */
    sealed interface Warning : ValidationIssue

    data object SystolicOutOfRange : Error
    data object DiastolicOutOfRange : Error
    data object PulseOutOfRange : Error
    data object SystolicNotAboveDiastolic : Error

    data object UnusualValues : Warning
    data object PossibleDuplicate : Warning
}

object ReadingValidator {
    val SYSTOLIC_RANGE = 50..300
    val DIASTOLIC_RANGE = 30..200
    val PULSE_RANGE = 25..250

    /** Minute unutar kojih se isto mjerenje smatra mogućim duplikatom. */
    const val DUPLICATE_WINDOW_MINUTES = 5L

    fun validate(systolic: Int, diastolic: Int, pulse: Int?): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (systolic !in SYSTOLIC_RANGE) issues += ValidationIssue.SystolicOutOfRange
        if (diastolic !in DIASTOLIC_RANGE) issues += ValidationIssue.DiastolicOutOfRange
        if (pulse != null && pulse !in PULSE_RANGE) issues += ValidationIssue.PulseOutOfRange
        if (systolic <= diastolic) issues += ValidationIssue.SystolicNotAboveDiastolic
        if (issues.isEmpty() && (systolic !in 70..250 || diastolic !in 40..150 || systolic - diastolic < 15)) {
            issues += ValidationIssue.UnusualValues
        }
        return issues
    }

    fun isPossibleDuplicate(new: Reading, existing: Reading): Boolean =
        new.systolic == existing.systolic &&
            new.diastolic == existing.diastolic &&
            new.pulse == existing.pulse &&
            kotlin.math.abs(java.time.Duration.between(new.measuredAt, existing.measuredAt).toMinutes()) <= DUPLICATE_WINDOW_MINUTES
}
