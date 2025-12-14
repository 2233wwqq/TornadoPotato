package com.example.tornadopotato.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ChatRoom::class, ChatMessage::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatRoomDao(): ChatRoomDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tornadopotato_database"
                )
                .fallbackToDestructiveMigration() // 버전 변경 시 기존 데이터 삭제 후 재생성 (개발용)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}