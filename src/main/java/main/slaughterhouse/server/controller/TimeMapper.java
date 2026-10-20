package main.slaughterhouse.server.controller;

import com.google.protobuf.Duration;
import com.google.type.DateTime;

import java.time.LocalDateTime;

/**
 * Converts between the domain's protobuf DateTime and LocalDateTime for JSON.
 * <p>
 * Jackson cannot read or write protobuf DateTime, so the web API uses
 * LocalDateTime. All times are UTC, like the times the DAOs return.
 */
public final class TimeMapper
{
  private TimeMapper()
  {
  }

  public static LocalDateTime toLocalDateTime(DateTime time)
  {
    if (time == null)
    {
      return null;
    }
    return LocalDateTime.of(time.getYear(), time.getMonth(), time.getDay(),
        time.getHours(), time.getMinutes(), time.getSeconds(), time.getNanos());
  }

  public static DateTime toDateTime(LocalDateTime time)
  {
    if (time == null)
    {
      return null;
    }
    return DateTime.newBuilder()
        .setYear(time.getYear())
        .setMonth(time.getMonthValue())
        .setDay(time.getDayOfMonth())
        .setHours(time.getHour())
        .setMinutes(time.getMinute())
        .setSeconds(time.getSecond())
        .setNanos(time.getNano())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}
