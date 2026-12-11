package hr.tlakopis.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ClassifierTest {
    private fun esc(s: Int, d: Int) = Classifier.classify(s, d, Guideline.ESC_ESH)
    private fun aha(s: Int, d: Int) = Classifier.classify(s, d, Guideline.AHA)

    @Test fun escBoundaries() {
        assertEquals(BpCategory.ESC_OPTIMAL, esc(119, 79))
        assertEquals(BpCategory.ESC_NORMAL, esc(120, 79))
        assertEquals(BpCategory.ESC_NORMAL, esc(110, 84))
        assertEquals(BpCategory.ESC_HIGH_NORMAL, esc(130, 70))
        assertEquals(BpCategory.ESC_HIGH_NORMAL, esc(115, 85))
        assertEquals(BpCategory.ESC_GRADE_1, esc(140, 80))
        assertEquals(BpCategory.ESC_GRADE_1, esc(125, 90))
        assertEquals(BpCategory.ESC_GRADE_2, esc(160, 95))
        assertEquals(BpCategory.ESC_GRADE_2, esc(135, 100))
        assertEquals(BpCategory.ESC_GRADE_3, esc(180, 90))
        assertEquals(BpCategory.ESC_GRADE_3, esc(150, 110))
    }

    @Test fun escUsesHigherOfTwo() {
        assertEquals(BpCategory.ESC_GRADE_2, esc(118, 104))
    }

    @Test fun ahaMatchesSheetsFormula() {
        assertEquals(BpCategory.AHA_NORMAL, aha(119, 79))
        assertEquals(BpCategory.AHA_ELEVATED, aha(125, 79))
        assertEquals(BpCategory.AHA_STAGE_1, aha(130, 70))
        assertEquals(BpCategory.AHA_STAGE_1, aha(118, 80))
        assertEquals(BpCategory.AHA_STAGE_2, aha(140, 85))
        assertEquals(BpCategory.AHA_STAGE_2, aha(125, 90))
        assertEquals(BpCategory.AHA_STAGE_2, aha(180, 100)) // granica: > 180, ne >=
        assertEquals(BpCategory.AHA_CRISIS, aha(181, 100))
        assertEquals(BpCategory.AHA_CRISIS, aha(150, 121))
    }

    @Test fun severityConsistentAcrossGuidelines() {
        assertEquals(Severity.NORMAL, esc(115, 75).severity)
        assertEquals(Severity.NORMAL, aha(115, 75).severity)
    }
}
