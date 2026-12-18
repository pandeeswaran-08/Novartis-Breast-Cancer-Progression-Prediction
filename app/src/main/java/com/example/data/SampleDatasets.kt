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

    // Matches FastAPI backend 30-feature WDBC schema (from novartis-backend/dataset/sample_dataset.csv)
    val WDBC_SAMPLE_CSV = """
        mean_radius,mean_texture,mean_perimeter,mean_area,mean_smoothness,mean_compactness,mean_concavity,mean_concave_points,mean_symmetry,mean_fractal_dimension,radius_error,texture_error,perimeter_error,area_error,smoothness_error,compactness_error,concavity_error,concave_points_error,symmetry_error,fractal_dimension_error,worst_radius,worst_texture,worst_perimeter,worst_area,worst_smoothness,worst_compactness,worst_concavity,worst_concave_points,worst_symmetry,worst_fractal_dimension
        19.55,28.77,133.6,1207.0,0.0926,0.2063,0.1784,0.1144,0.1893,0.06232,0.8426,1.199,7.158,106.4,0.006356,0.04765,0.03863,0.01519,0.01936,0.005252,25.05,36.27,178.6,1926.0,0.1281,0.5329,0.4251,0.1941,0.2818,0.1005
        11.13,16.62,70.47,381.1,0.08151,0.03834,0.01369,0.0137,0.1511,0.06148,0.1415,0.9671,0.968,9.704,0.005883,0.006263,0.009398,0.006189,0.02009,0.002377,11.68,20.29,74.35,421.1,0.103,0.06219,0.0458,0.04044,0.2383,0.07083
        13.82,24.49,92.33,595.9,0.1162,0.1681,0.1357,0.06759,0.2275,0.07237,0.4751,1.528,2.974,39.05,0.00968,0.03856,0.03476,0.01616,0.02434,0.006995,16.01,32.94,106.0,788.0,0.1794,0.3966,0.3381,0.1521,0.3651,0.1183
        16.5,18.29,106.6,838.1,0.09686,0.08468,0.05862,0.04835,0.1495,0.05593,0.3389,1.439,2.344,33.58,0.007257,0.01805,0.01832,0.01033,0.01694,0.002001,18.13,25.45,117.2,1009.0,0.1338,0.1679,0.1663,0.09123,0.2394,0.06469
        21.56,22.39,142.0,1479.0,0.111,0.1159,0.2439,0.1389,0.1726,0.05623,1.176,1.256,7.673,158.7,0.0103,0.02891,0.05198,0.02454,0.01114,0.004239,25.45,26.4,166.1,2027.0,0.141,0.2113,0.4107,0.2216,0.206,0.07115
    """.trimIndent()

    // Deliberately invalid sample missing required WDBC columns to verify backend validation rejection
    val WDBC_INVALID_CSV = """
        mean_texture,mean_perimeter,mean_area,mean_smoothness
        28.77,133.6,1207.0,0.0926
        not_a_number,70.47,381.1,0.08151
    """.trimIndent()
}
