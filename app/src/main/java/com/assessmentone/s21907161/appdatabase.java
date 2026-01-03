package com.assessmentone.s21907161;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

//database class
@Database(entities = {emgcontact.class}, version = 1)
public abstract class appdatabase extends RoomDatabase {
    public abstract emgcontactdao emgcontactdao();

    private static volatile appdatabase INSTANCE;


    public static appdatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (appdatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    appdatabase.class, "emgcontact_database")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
