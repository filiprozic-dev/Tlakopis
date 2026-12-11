package hr.tlakopis.core

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValidationTest {
    @Test fun validReading() = assertEquals(emptyList(), ReadingValidator.validate(128, 84, 66))

    @Test fun testEntryRejected() {
        val issues = ReadingValidator.validate(1, 1, 1)
        assertTrue(ValidationIssue.SystolicOutOfRange in issues)
        assertTrue(ValidationIssue.DiastolicOutOfRange in issues)
        assertTrue(ValidationIssue.PulseOutOfRange in issues)
    }

    @Test fun swappedValuesRejected() =
        assertTrue(ValidationIssue.SystolicNotAboveDiastolic in ReadingValidator.validate(80, 120, null))

    @Test fun unusualWarns() =
        assertEquals(listOf(ValidationIssue.UnusualValues), ReadingValidator.validate(260, 100, 70))

    @Test fun duplicateDetection() {
        val t = LocalDateTime.of(2026, 1, 10, 17, 6)
        val a = Reading(measuredAt = t, systolic = 130, diastolic = 85, pulse = 60, period = DayPeriod.AFTERNOON)
        assertTrue(ReadingValidator.isPossibleDuplicate(a.copy(measuredAt = t.plusMinutes(2)), a))
        assertFalse(ReadingValidator.isPossibleDuplicate(a.copy(measuredAt = t.plusMinutes(30)), a))
        assertFalse(ReadingValidator.isPossibleDuplicate(a.copy(systolic = 131), a))
    }
}
