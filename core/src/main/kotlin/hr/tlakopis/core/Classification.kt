package hr.tlakopis.core

/** Smjernice prema kojima se tlak razvrstava. */
enum class Guideline { ESC_ESH, AHA }

/** Razina ozbiljnosti, zajednička za obje smjernice – koristi se za boju u UI-ju. */
enum class Severity { NORMAL, ELEVATED, STAGE_1, STAGE_2, SEVERE }

/**
 * Kategorija krvnog tlaka. [labelHr] / [labelEn] su nazivi za prikaz,
 * [severity] određuje boju.
 */
enum class BpCategory(val guideline: Guideline, val labelHr: String, val severity: Severity, val labelEn: String) {
    // ESC/ESH 2018
    ESC_OPTIMAL(Guideline.ESC_ESH, "Optimalan", Severity.NORMAL, "Optimal"),
    ESC_NORMAL(Guideline.ESC_ESH, "Normalan", Severity.NORMAL, "Normal"),
    ESC_HIGH_NORMAL(Guideline.ESC_ESH, "Visoko-normalan", Severity.ELEVATED, "High normal"),
    ESC_GRADE_1(Guideline.ESC_ESH, "Hipertenzija 1. stupnja", Severity.STAGE_1, "Grade 1 hypertension"),
    ESC_GRADE_2(Guideline.ESC_ESH, "Hipertenzija 2. stupnja", Severity.STAGE_2, "Grade 2 hypertension"),
    ESC_GRADE_3(Guideline.ESC_ESH, "Hipertenzija 3. stupnja", Severity.SEVERE, "Grade 3 hypertension"),

    // AHA/ACC 2017 (isto kao u izvornom Google Sheetsu)
    AHA_NORMAL(Guideline.AHA, "Normalan", Severity.NORMAL, "Normal"),
    AHA_ELEVATED(Guideline.AHA, "Povišen", Severity.ELEVATED, "Elevated"),
    AHA_STAGE_1(Guideline.AHA, "Visoki tlak (1. st.)", Severity.STAGE_1, "Stage 1 hypertension"),
    AHA_STAGE_2(Guideline.AHA, "Visoki tlak (2. st.)", Severity.STAGE_2, "Stage 2 hypertension"),
    AHA_CRISIS(Guideline.AHA, "Hipertenzivna kriza", Severity.SEVERE, "Hypertensive crisis"),
}

object Classifier {

    fun classify(systolic: Int, diastolic: Int, guideline: Guideline = Guideline.ESC_ESH): BpCategory =
        when (guideline) {
            Guideline.ESC_ESH -> esc(systolic, diastolic)
            Guideline.AHA -> aha(systolic, diastolic)
        }

    /** ESC/ESH 2018: ako sistolički i dijastolički padaju u različite kategorije, vrijedi viša. */
    private fun esc(sys: Int, dia: Int): BpCategory {
        val bySys = when {
            sys >= 180 -> 5
            sys >= 160 -> 4
            sys >= 140 -> 3
            sys >= 130 -> 2
            sys >= 120 -> 1
            else -> 0
        }
        val byDia = when {
            dia >= 110 -> 5
            dia >= 100 -> 4
            dia >= 90 -> 3
            dia >= 85 -> 2
            dia >= 80 -> 1
            else -> 0
        }
        return when (maxOf(bySys, byDia)) {
            0 -> BpCategory.ESC_OPTIMAL
            1 -> BpCategory.ESC_NORMAL
            2 -> BpCategory.ESC_HIGH_NORMAL
            3 -> BpCategory.ESC_GRADE_1
            4 -> BpCategory.ESC_GRADE_2
            else -> BpCategory.ESC_GRADE_3
        }
    }

    /** AHA 2017 – ista logika i redoslijed kao formula u stupcu "Status" u Sheetsu. */
    private fun aha(sys: Int, dia: Int): BpCategory = when {
        sys > 180 || dia > 120 -> BpCategory.AHA_CRISIS
        sys >= 140 || dia >= 90 -> BpCategory.AHA_STAGE_2
        sys >= 130 || dia >= 80 -> BpCategory.AHA_STAGE_1
        sys >= 120 -> BpCategory.AHA_ELEVATED
        else -> BpCategory.AHA_NORMAL
    }
}
