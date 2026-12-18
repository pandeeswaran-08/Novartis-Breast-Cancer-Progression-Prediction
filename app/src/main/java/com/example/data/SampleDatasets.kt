package com.example.data

object SampleDatasets {

    // Matches 05_Dataset_Upload, 06_Dataset_Preview, 14_Batch_Prediction_Summary (24 patients, 14 cols)
    val COHORT_BATCH_DEC_CSV = """
        record_id,age,tumour_size_mm,er_status,pr_status,her2_status,lymph_nodes,histologic_grade,ki67_index,menopausal_status,lvi_present,margin_status,clinic_site,cohort_tag
        P-001,44,24.0,Positive,Positive,Negative,1,2,14.0,Pre,No,Negative,Mumbai-01,Dec2026
        P-002,52,16.5,Positive,Positive,Negative,0,1,10.5,Post,No,Negative,Mumbai-01,Dec2026
        P-003,61,34.2,Negative,Negative,Positive,3,3,38.0,Post,Yes,Negative,Delhi-02,Dec2026
        P-004,48,19.0,Positive,Positive,Negative,0,2,12.0,Pre,No,Negative,Bengaluru-01,Dec2026
        P-005,57,21.5,Positive,Positive,Negative,0,2,15.0,Post,No,Negative,Chennai-03,Dec2026
        P-006,39,41.0,Negative,Negative,Negative,4,3,46.0,Pre,Yes,Positive,Mumbai-01,Dec2026
        P-007,63,14.8,Positive,Positive,Negative,0,1,9.0,Post,No,Negative,Pune-02,Dec2026
        P-008,50,22.3,Positive,Positive,Negative,1,2,16.5,Post,No,Negative,Delhi-02,Dec2026
        P-009,46,18.2,Positive,Positive,Negative,0,1,11.0,Pre,No,Negative,Bengaluru-01,Dec2026
        P-010,67,38.5,Negative,Positive,Positive,3,3,41.0,Post,Yes,Negative,Mumbai-01,Dec2026
        P-011,54,15.0,Positive,Positive,Negative,0,1,8.5,Post,No,Negative,Chennai-03,Dec2026
        P-012,42,20.4,Positive,Positive,Negative,0,2,13.5,Pre,No,Negative,Pune-02,Dec2026
        P-013,59,31.6,Negative,Negative,Positive,2,3,34.0,Post,Yes,Negative,Delhi-02,Dec2026
        P-014,49,17.5,Positive,Positive,Negative,0,2,12.5,Pre,No,Negative,Mumbai-01,Dec2026
        P-015,62,23.1,Positive,Positive,Negative,1,2,17.0,Post,No,Negative,Bengaluru-01,Dec2026
        P-016,45,14.2,Positive,Positive,Negative,0,1,9.5,Pre,No,Negative,Chennai-03,Dec2026
        P-017,56,26.0,Positive,Negative,Negative,1,2,19.0,Post,No,Negative,Pune-02,Dec2026
        P-018,64,43.0,Negative,Negative,Negative,5,3,52.0,Post,Yes,Positive,Mumbai-01,Dec2026
        P-019,51,18.9,Positive,Positive,Negative,0,2,14.0,Post,No,Negative,Delhi-02,Dec2026
        P-020,47,21.0,Positive,Positive,Negative,0,2,15.5,Pre,No,Negative,Bengaluru-01,Dec2026
        P-021,60,16.0,Positive,Positive,Negative,0,1,10.0,Post,No,Negative,Chennai-03,Dec2026
        P-022,53,22.8,Positive,Positive,Negative,1,2,16.0,Post,No,Negative,Pune-02,Dec2026
        P-023,43,17.0,Positive,Positive,Negative,0,1,11.5,Pre,No,Negative,Mumbai-01,Dec2026
        P-024,58,19.5,Positive,Positive,Negative,0,2,13.0,Post,No,Negative,Delhi-02,Dec2026
    """.trimIndent()

    // Matches 13_Validation_Error___Missing_Features (missing er_status & tumour_size_mm, invalid age "N/A", duplicates, extra cols)
    val INCOMPLETE_RECORDS_CSV = """
        record_id,age,pr_status,her2_status,lymph_nodes,histologic_grade,ki67_index,menopausal_status,lvi_present,margin_status,extra_note_1,extra_note_2,extra_note_3
        P-091,51,Positive,Negative,1,2,18.0,Post,No,Negative,ward_b,batch_9,pending
        P-092,47,Negative,Positive,2,3,31.0,Pre,Yes,Negative,ward_a,batch_9,pending
        P-093,62,Positive,Negative,0,2,14.0,Post,No,Negative,ward_b,batch_9,ok
        P-093,N/A,Negative,Negative,3,3,44.0,Post,Yes,Positive,ward_c,batch_9,flagged
    """.trimIndent()

    val SINGLE_PATIENT_CSV = """
        record_id,age,tumour_size_mm,er_status,pr_status,her2_status,lymph_nodes,histologic_grade,ki67_index,menopausal_status,lvi_present,margin_status
        P-004,58,36.5,Negative,Negative,Positive,3,3,42.0,Post,Yes,Negative
    """.trimIndent()

    val VALIDATION_COHORT_NOV_CSV = """
        record_id,age,tumour_size_mm,er_status,pr_status,her2_status,lymph_nodes,histologic_grade,ki67_index,menopausal_status,lvi_present,margin_status,site
        P-101,49,17.2,Positive,Positive,Negative,0,1,11.0,Pre,No,Negative,NovCohort
        P-102,55,20.5,Positive,Positive,Negative,1,2,14.5,Post,No,Negative,NovCohort
        P-103,60,15.8,Positive,Positive,Negative,0,1,9.5,Post,No,Negative,NovCohort
        P-104,43,22.0,Positive,Positive,Negative,0,2,15.0,Pre,No,Negative,NovCohort
        P-105,52,18.4,Positive,Positive,Negative,0,2,12.0,Post,No,Negative,NovCohort
        P-106,66,29.0,Negative,Positive,Negative,2,2,24.0,Post,No,Negative,NovCohort
        P-107,47,16.1,Positive,Positive,Negative,0,1,10.0,Pre,No,Negative,NovCohort
        P-108,58,21.0,Positive,Positive,Negative,0,2,14.0,Post,No,Negative,NovCohort
        P-109,50,19.3,Positive,Positive,Negative,0,2,13.0,Post,No,Negative,NovCohort
        P-110,41,24.5,Positive,Negative,Negative,1,2,18.5,Pre,No,Negative,NovCohort
        P-111,63,14.9,Positive,Positive,Negative,0,1,8.8,Post,No,Negative,NovCohort
        P-112,54,17.7,Positive,Positive,Negative,0,2,12.2,Post,No,Negative,NovCohort
    """.trimIndent()
}
