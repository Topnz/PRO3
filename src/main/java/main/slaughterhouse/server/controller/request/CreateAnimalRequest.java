package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import main.slaughterhouse.domain.AnimalType;

import java.time.LocalDateTime;

/**
 * Body of POST /api/animals. The database chooses the id, and the service sets
 * the registration time when a species is given.
 * <p>
 * Arrived only: {"arrivalTime": "2026-10-20T08:00:00", "origin": "Denmark"}
 * <br>
 * Arrived and registered: add "species": "PIG" and "weight": 110.5
 */
public record CreateAnimalRequest(@NotNull LocalDateTime arrivalTime, AnimalType species,
                                  @PositiveOrZero Float weight, String origin)
{
  /**
   * weight is a Float so it can be left out of the JSON (a primitive float
   * would make Jackson reject a missing weight). Animal uses 0 for "not weighed".
   */
  public float weightOrZero()
  {
    return weight == null ? 0 : weight;
  }
}
