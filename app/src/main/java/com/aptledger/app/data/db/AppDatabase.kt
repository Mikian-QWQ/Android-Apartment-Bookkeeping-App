package com.aptledger.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aptledger.app.data.db.dao.BillDao
import com.aptledger.app.data.db.dao.BuildingDao
import com.aptledger.app.data.db.dao.ExpenseRecordDao
import com.aptledger.app.data.db.dao.LeaseDao
import com.aptledger.app.data.db.dao.MeterReadingDao
import com.aptledger.app.data.db.dao.PaymentRecordDao
import com.aptledger.app.data.db.dao.RoomDao
import com.aptledger.app.data.db.entity.BillEntity
import com.aptledger.app.data.db.entity.BuildingEntity
import com.aptledger.app.data.db.entity.ExpenseRecordEntity
import com.aptledger.app.data.db.entity.LeaseEntity
import com.aptledger.app.data.db.entity.MeterReadingEntity
import com.aptledger.app.data.db.entity.PaymentRecordEntity
import com.aptledger.app.data.db.entity.RoomEntity

@Database(
    entities = [
        BuildingEntity::class,
        RoomEntity::class,
        LeaseEntity::class,
        MeterReadingEntity::class,
        BillEntity::class,
        PaymentRecordEntity::class,
        ExpenseRecordEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun buildingDao(): BuildingDao
    abstract fun roomDao(): RoomDao
    abstract fun leaseDao(): LeaseDao
    abstract fun meterReadingDao(): MeterReadingDao
    abstract fun billDao(): BillDao
    abstract fun paymentRecordDao(): PaymentRecordDao
    abstract fun expenseRecordDao(): ExpenseRecordDao

    companion object {
        const val DATABASE_NAME = "apt_ledger.db"
        const val CURRENT_DB_VERSION = 2

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Drop custom partial unique index before Room's validateMigration() runs;
                // DatabaseCallback.onOpen() immediately recreates it after upgrade validation succeeds.
                db.execSQL("DROP INDEX IF EXISTS idx_leases_single_active_per_room")
                db.execSQL("ALTER TABLE rooms ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE leases ADD COLUMN tenantIdCard TEXT NOT NULL DEFAULT ''")
            }
        }

        const val CREATE_SINGLE_ACTIVE_LEASE_INDEX_SQL =
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_leases_single_active_per_room ON leases(roomId) WHERE status = 'ACTIVE'"

        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(DatabaseCallback())
                .build()
        }

        fun buildInMemory(context: Context): AppDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            )
                .allowMainThreadQueries()
                .addMigrations(MIGRATION_1_2)
                .addCallback(DatabaseCallback())
                .build()
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL(CREATE_SINGLE_ACTIVE_LEASE_INDEX_SQL)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL(CREATE_SINGLE_ACTIVE_LEASE_INDEX_SQL)
            }
        }
    }
}
