package com.example.popravniklkpt1;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

@Entity(tableName = "continents")
public class Continent {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @SerializedName("code")
    public String code;

    @SerializedName("name")
    public String name;

    @SerializedName("areaSqKm")
    public double areaSqKm;

    @SerializedName("population")
    public long population;

    @SerializedName("countries")
    public int countries;
}