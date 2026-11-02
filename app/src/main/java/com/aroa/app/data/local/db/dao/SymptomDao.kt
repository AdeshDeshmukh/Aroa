package com.aroa.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aroa.app.data.local.db.entity.SymptomCategoryEntity
import com.aroa.app.data.local.db.entity.SymptomOptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SymptomDao {

    @Query("SELECT * FROM symptom_category ORDER BY sort_order ASC")
    fun getAllCategories(): Flow<List<SymptomCategoryEntity>>

    @Query("SELECT * FROM symptom_category ORDER BY sort_order ASC")
    suspend fun getAllCategoriesOnce(): List<SymptomCategoryEntity>

    @Query("SELECT * FROM symptom_option WHERE category_id = :categoryId ORDER BY sort_order ASC")
    fun getOptionsForCategory(categoryId: String): Flow<List<SymptomOptionEntity>>

    @Query("SELECT * FROM symptom_option ORDER BY sort_order ASC")
    fun getAllOptions(): Flow<List<SymptomOptionEntity>>

    @Query("SELECT * FROM symptom_option ORDER BY sort_order ASC")
    suspend fun getAllOptionsOnce(): List<SymptomOptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<SymptomCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOptions(options: List<SymptomOptionEntity>)
}

