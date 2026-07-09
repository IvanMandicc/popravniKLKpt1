package com.example.popravniklkpt1;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ContinentDao {

    @Insert
    void insertAll(List<Continent> continents);

    @Query("DELETE FROM continents")
    void deleteAll();

    @Query("SELECT * FROM continents")
    List<Continent> getAll();

    @Query("SELECT * FROM continents LIMIT 1 OFFSET 2")
    Continent getThird();
}