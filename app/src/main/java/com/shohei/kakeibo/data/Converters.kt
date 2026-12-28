package com.shohei.kakeibo.data

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

class Converters {
    // LocalDate <-> 1970-01-01からの日数
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    // Instant <-> 1970-01-01 00:00 UTCからのミリ秒
    @TypeConverter
    fun instantToEpochMilli(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun epochMilliToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}
