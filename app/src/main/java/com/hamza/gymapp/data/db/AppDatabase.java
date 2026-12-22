package com.hamza.gymapp.data.db;

import android.content.Context;

import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.hamza.gymapp.data.dao.BodyDao;
import com.hamza.gymapp.data.dao.ExerciseDao;
import com.hamza.gymapp.data.dao.ProfileDao;
import com.hamza.gymapp.data.dao.ProgramDao;
import com.hamza.gymapp.data.dao.UserDao;
import com.hamza.gymapp.data.dao.WorkoutDao;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.Exercise;
import com.hamza.gymapp.data.entity.ExerciseMuscle;
import com.hamza.gymapp.data.entity.ExerciseSet;
import com.hamza.gymapp.data.entity.Muscle;
import com.hamza.gymapp.data.entity.Profile;
import com.hamza.gymapp.data.entity.Program;
import com.hamza.gymapp.data.entity.ProgramDay;
import com.hamza.gymapp.data.entity.ProgramExercise;
import com.hamza.gymapp.data.entity.StepDay;
import com.hamza.gymapp.data.entity.User;
import com.hamza.gymapp.data.entity.Workout;
import com.hamza.gymapp.data.entity.WorkoutExercise;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Uygulamanın veritabanı (gymapp.db). Şema değiştiğinde sürüm artırılır ve geçiş eklenir;
 * güncellemede kullanıcı verisi korunur.
 */
@Database(
        entities = {
                User.class, Profile.class,
                Muscle.class, Exercise.class, ExerciseMuscle.class,
                Program.class, ProgramDay.class, ProgramExercise.class,
                Workout.class, WorkoutExercise.class, ExerciseSet.class,
                BodyEntry.class, StepDay.class
        },
        version = 3,
        exportSchema = true,
        // Otomatik geçişler (şema JSON'ları app/schemas altında). v1 → v2: exercises'a thumbnailUrl
        // ve imageLicense. v2 → v3: body_entries (kilo/ölçü) ve step_days (günlük adım) tabloları.
        autoMigrations = {
                @AutoMigration(from = 1, to = 2),
                @AutoMigration(from = 2, to = 3)
        })
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "gymapp.db";

    /** Uygulama boyunca tek veritabanı örneği (singleton) */
    private static volatile AppDatabase instance;

    /** Veritabanı işleri için arka plan thread havuzu (Room ana thread'de sorguya izin vermez). */
    public static final ExecutorService databaseExecutor = Executors.newFixedThreadPool(4);

    public abstract UserDao userDao();

    public abstract ProfileDao profileDao();

    public abstract ExerciseDao exerciseDao();

    public abstract ProgramDao programDao();

    public abstract WorkoutDao workoutDao();

    public abstract BodyDao bodyDao();

    /** Veritabanını ilk çağrıda oluşturur, sonra hep aynı örneği döndürür. */
    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, DATABASE_NAME).build();
                }
            }
        }
        return instance;
    }
}
