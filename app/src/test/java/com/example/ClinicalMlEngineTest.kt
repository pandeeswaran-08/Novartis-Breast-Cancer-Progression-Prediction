package com.example

import com.example.data.SampleDatasets
import com.example.ml.ClinicalMlEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClinicalMlEngineTest {

    @Test
    fun validCohortCsvPassesSchemaValidationAndRunsInference() {
        val result = ClinicalMlEngine.parseAndValidateCsv(
            fileName = "cohort_batch_dec.csv",
            rawBytes = SampleDatasets.COHORT_BATCH_DEC_CSV.toByteArray(),
        )
        assertTrue(result.isValid)
        assertEquals(24, result.rowCount)
        assertEquals(14, result.columnCount)
        assertEquals(12, result.matchedFeaturesCount)
        assertEquals(2, result.unsupportedColumnsCount)
        assertTrue(result.missingColumns.isEmpty())

        val predictions = ClinicalMlEngine.predictCohort("PRED-TEST", result.parsedRows)
        assertEquals(24, predictions.size)
        assertTrue(predictions.all { it.probabilityPct in 4.0..95.0 })
        assertTrue(predictions.any { it.outcome == "Progression" })
        assertTrue(predictions.any { it.outcome == "No Progression" })
    }

    @Test
    fun incompleteCsvBlocksValidationWithExactMissingFeatures() {
        val result = ClinicalMlEngine.parseAndValidateCsv(
            fileName = "incomplete_records.xlsx",
            rawBytes = SampleDatasets.INCOMPLETE_RECORDS_CSV.toByteArray(),
        )
        assertFalse(result.isValid)
        assertTrue(result.missingColumns.contains("er_status"))
        assertTrue(result.missingColumns.contains("tumour_size_mm"))
        assertEquals(1, result.duplicateIdsCount)
        assertTrue(result.invalidTypesCount >= 1)
    }
}
