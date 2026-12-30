package cz.utb.steppy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DailySteps::class, HourlyActivity::class, SensorState::class],
    version = 2,
    exportSchema = false,
)
abstract class SteppyDatabase : RoomDatabase() {
    abstract fun stepsDao(): StepsDao

    companion object {
        fun create(context: Context): SteppyDatabase =
            Room.databaseBuilder(context, SteppyDatabase::class.java, "steppy.db")
                .addMigrations(AddHourlyActivity)
                .build()
    }
}

/** Keeps the steps saved by the first version of the app. */
private object AddHourlyActivity : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `hourly_activity` (`date` TEXT NOT NULL, " +
                "`hour` INTEGER NOT NULL, `steps` INTEGER NOT NULL, " +
                "`activeMillis` INTEGER NOT NULL, `ascentMeters` REAL NOT NULL, " +
                "`descentMeters` REAL NOT NULL, PRIMARY KEY(`date`, `hour`))",
        )
        db.execSQL("ALTER TABLE `sensor_state` ADD COLUMN `lastReadAt` INTEGER NOT NULL DEFAULT 0")
    }
}
