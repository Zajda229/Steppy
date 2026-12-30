package cz.utb.steppy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DailySteps::class, SensorState::class], version = 1, exportSchema = false)
abstract class SteppyDatabase : RoomDatabase() {
    abstract fun stepsDao(): StepsDao

    companion object {
        fun create(context: Context): SteppyDatabase =
            Room.databaseBuilder(context, SteppyDatabase::class.java, "steppy.db").build()
    }
}
