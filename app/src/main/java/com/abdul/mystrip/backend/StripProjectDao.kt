package com.abdul.mystrip.backend

import androidx.room.Update
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StripProjectDao {
    // 1. CREATE: SAVE PR0JECTS TO THE DATABASE
    // suspend means this function will run on a background thread
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: StripProject)

    // 2. READ: GET ALL THE PROJECT TO SHOW IN THE HOME SCREEN
    // use flow to do UI automatically update the latest data
    @Query("SELECT * FROM projects_table ORDER BY timestamp DESC")
    fun getAllProjects(): Flow<List<StripProject>>

    // 3. READ SINGLE: GET ONE OF THE SPECIFIC PROJECT BASED ON ID
    @Query("SELECT * FROM projects_table WHERE id = :projectId")
    suspend fun getProjectById(projectId: Int): StripProject?

    // 4. DELETE: DELETE THE PROJECT
    @Delete
    suspend fun deleteProject(project: StripProject)

    // 5. UPDATE: UPDATE THE PROJECT
    @Update
    suspend fun update(project: StripProject)
}