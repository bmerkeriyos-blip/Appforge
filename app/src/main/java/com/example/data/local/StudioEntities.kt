package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
  @PrimaryKey val id: String,
  val name: String,
  val folderName: String,
  val formatName: String,
  val packageId: String,
  val rootPath: String,
  val isFavorite: Boolean = false,
  val createdAt: Long,
  val updatedAt: Long,
  val lastOpenedAt: Long,
  val fileCount: Int = 0,
  val totalSizeBytes: Long = 0L,
  val errorCount: Int = 0,
  val warningCount: Int = 0,
)

@Entity(tableName = "build_records")
data class BuildRecordEntity(
  @PrimaryKey val id: String,
  val projectId: String,
  val projectName: String,
  val engineId: String,
  val engineName: String,
  val variantName: String,
  val outputTypeName: String,
  val statusName: String,
  val durationMs: Long,
  val artifactPath: String? = null,
  val artifactSizeBytes: Long = 0L,
  val errorCount: Int = 0,
  val warningCount: Int = 0,
  val logText: String,
  val timestamp: Long,
)

@Entity(tableName = "custom_templates")
data class CustomTemplateEntity(
  @PrimaryKey val id: String,
  val title: String,
  val categoryName: String,
  val description: String,
  val targetFormatName: String,
  val tagsCsv: String,
  val filesJson: String,
  val designerJson: String,
  val createdAt: Long,
)
