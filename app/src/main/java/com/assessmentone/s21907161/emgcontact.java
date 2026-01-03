package com.assessmentone.s21907161;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "emgcontacts")
public class emgcontact {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String name;
    public String surname;
    public String phone;
    public String sms;

    public emgcontact(String title, String name, String surname, String phone, String sms) {
        this.title = title;
        this.name = name;
        this.surname = surname;
        this.phone = phone;
        this.sms = sms;
    }

}
