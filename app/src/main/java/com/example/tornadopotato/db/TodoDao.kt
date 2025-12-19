package com.example.tornadopotato.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Insert
    suspend fun insert(todo: Todo)

    @Query("SELECT * FROM todos WHERE deadline IS NOT NULL ORDER BY deadline ASC")
    fun getTodosWithDeadline(): Flow<List<Todo>>

    @Query("SELECT * FROM todos WHERE deadline IS NULL")
    fun getTodosWithoutDeadline(): Flow<List<Todo>>
}
