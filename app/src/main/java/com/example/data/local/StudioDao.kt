package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
  @Query("SELECT * FROM projects ORDER BY lastOpenedAt DESC")
  fun observeAllProjects(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
  suspend fun getProjectById(id: String): ProjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProject(project: ProjectEntity)

  @Update
  suspend fun updateProject(project: ProjectEntity)

  @Query("DELETE FROM projects WHERE id = :id")
  suspend fun deleteProjectById(id: String)

  @Query("UPDATE projects SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: String, favorite: Boolean)

  @Query("UPDATE projects SET lastOpenedAt = :timestamp WHERE id = :id")
  suspend fun touchLastOpened(id: String, timestamp: Long)
}

@Dao
interface BuildRecordDao {
  @Query("SELECT * FROM build_records ORDER BY timestamp DESC LIMIT 100")
  fun observeBuildHistory(): Flow<List<BuildRecordEntity>>

  @Query("SELECT * FROM build_records WHERE projectId = :projectId ORDER BY timestamp DESC")
  fun observeProjectBuilds(projectId: String): Flow<List<BuildRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBuildRecord(record: BuildRecordEntity)

  @Query("DELETE FROM build_records WHERE id = :id")
  suspend fun deleteBuildRecord(id: String)

  @Query("DELETE FROM build_records")
  suspend fun clearBuildHistory()
}

@Dao
interface CustomTemplateDao {
  @Query("SELECT * FROM custom_templates ORDER BY createdAt DESC")
  fun observeCustomTemplates(): Flow<List<CustomTemplateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTemplate(template: CustomTemplateEntity)

  @Query("DELETE FROM custom_templates WHERE id = :id")
  suspend fun deleteTemplateById(id: String)
}
