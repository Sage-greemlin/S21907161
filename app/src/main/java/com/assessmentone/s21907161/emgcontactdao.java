package com.assessmentone.s21907161;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
@Dao
public abstract class emgcontactdao {
    @Insert
    public abstract long insert(emgcontact emgcontact);

    @Query("Select * from emgcontacts ORDER BY id DESC limit 1")
    public abstract emgcontact getlastemgcontact();

    public emgcontact getLast() {
        return getLast();
    }
}
