package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import main.slaughterhouse.domain.AnimalType;

import java.time.LocalDateTime;

/**
 * Body of PUT /api/animals/{id}. The id comes from the URL, and the
 * registration time is kept (or set by the service when the animal is
 * registered by this update).
 */
public record UpdateAnimalRequest(@NotNull LocalDateTime arrivalTime, AnimalType species,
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
