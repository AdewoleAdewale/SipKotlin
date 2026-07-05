package com.sipcore.mobile

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SipCredentialEntity::class,
        ChatMessageEntity::class,
        ConversationEntity::class,
        CallLogEntity::class,
        ContactGroupEntity::class,
        LocalContactEntity::class,
        ContactGroupMemberEntity::class
    ],
    version = 2
)
abstract class SipCoreDatabase : RoomDatabase() {

    abstract fun dao(): SipCoreDao

    companion object {
        @Volatile
        private var INSTANCE: SipCoreDatabase? = null

        fun getDatabase(context: Context): SipCoreDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SipCoreDatabase::class.java,
                    "sipcore.db"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}