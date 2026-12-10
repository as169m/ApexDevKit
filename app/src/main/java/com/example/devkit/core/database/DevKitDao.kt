package com.example.devkit.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SnippetDao {
    @Query("SELECT * FROM snippets ORDER BY isFavorite DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<SnippetEntity>>

    @Query("SELECT COUNT(*) FROM snippets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snippet: SnippetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snippets: List<SnippetEntity>)

    @Update
    suspend fun update(snippet: SnippetEntity)

    @Query("DELETE FROM snippets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ToolHistoryDao {
    @Query("SELECT * FROM tool_history ORDER BY executedAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<ToolHistoryEntity>>

    @Insert
    suspend fun insert(entry: ToolHistoryEntity)

    @Query("DELETE FROM tool_history")
    suspend fun clearAll()
}

@Dao
interface ToolFavoriteDao {
    @Query("SELECT * FROM tool_favorites ORDER BY sortOrder ASC, pinnedAtMs ASC")
    fun observeFavorites(): Flow<List<ToolFavoriteEntity>>

    @Query("SELECT COUNT(*) FROM tool_favorites")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fav: ToolFavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favs: List<ToolFavoriteEntity>)

    @Query("DELETE FROM tool_favorites WHERE toolId = :toolId")
    suspend fun remove(toolId: String)
}

@Dao
interface ProjectWorkspaceDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ProjectWorkspaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(project: ProjectWorkspaceEntity): Long

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SavedApiRequestDao {
    @Query("SELECT * FROM api_requests ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<SavedApiRequestEntity>>

    @Query("SELECT COUNT(*) FROM api_requests")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: SavedApiRequestEntity): Long

    @Query("DELETE FROM api_requests WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScratchpadDao {
    @Query("SELECT * FROM scratchpads ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ScratchpadEntity>>

    @Query("SELECT COUNT(*) FROM scratchpads")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pad: ScratchpadEntity): Long

    @Update
    suspend fun update(pad: ScratchpadEntity)

    @Query("DELETE FROM scratchpads WHERE id = :id")
    suspend fun deleteById(id: Long)
}
