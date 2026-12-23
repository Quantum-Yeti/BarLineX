package me.theoria.barlinex.data.local;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
        entities = {BarcodeEntity.class},
        version = 6,
        exportSchema = true
)
public abstract class BarcodeDatabase extends RoomDatabase {

    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // No schema changes.
        }
    };

    public abstract BarcodeDao savedBarcodeDao();

}