package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BreastCareDao {

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    @Query("SELECT * FROM datasets WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeDatasetsForUser(userId: Long): Flow<List<DatasetEntity>>

    @Query("SELECT * FROM datasets WHERE id = :datasetId LIMIT 1")
    suspend fun getDatasetById(datasetId: String): DatasetEntity?

    @Query("SELECT * FROM datasets WHERE id = :datasetId LIMIT 1")
    fun observeDatasetById(datasetId: String): Flow<DatasetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDataset(dataset: DatasetEntity)

    @Query("DELETE FROM datasets WHERE userId = :userId")
    suspend fun deleteDatasetsForUser(userId: Long)

    @Query("SELECT * FROM prediction_records WHERE userId = :userId ORDER BY createdAt DESC")
    fun observePredictionsForUser(userId: Long): Flow<List<PredictionRecordEntity>>

    @Query("SELECT * FROM prediction_records WHERE id = :predictionId LIMIT 1")
    fun observePredictionById(predictionId: String): Flow<PredictionRecordEntity?>

    @Query("SELECT * FROM prediction_records WHERE id = :predictionId LIMIT 1")
    suspend fun getPredictionById(predictionId: String): PredictionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrediction(record: PredictionRecordEntity)

    @Query("DELETE FROM prediction_records WHERE id = :predictionId")
    suspend fun deletePredictionById(predictionId: String)

    @Query("DELETE FROM prediction_records WHERE userId = :userId")
    suspend fun deletePredictionsForUser(userId: Long)

    @Query("SELECT * FROM patient_predictions WHERE predictionId = :predictionId ORDER BY id ASC")
    fun observePatientsForPrediction(predictionId: String): Flow<List<PatientPredictionEntity>>

    @Query("SELECT * FROM patient_predictions WHERE predictionId = :predictionId ORDER BY id ASC")
    suspend fun getPatientsForPrediction(predictionId: String): List<PatientPredictionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatientPredictions(patients: List<PatientPredictionEntity>)

    @Query("DELETE FROM patient_predictions WHERE predictionId = :predictionId")
    suspend fun deletePatientsForPrediction(predictionId: String)

    @Query("DELETE FROM patient_predictions WHERE predictionId IN (SELECT id FROM prediction_records WHERE userId = :userId)")
    suspend fun deleteAllPatientsForUser(userId: Long)
}
