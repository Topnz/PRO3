package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import main.slaughterhouse.domain.PartType;

/**
 * Body of POST /api/parts. The database chooses the id, and the service sets
 * the registration time.
 * <p>
 * Not on a tray yet: {"animalId": 100002, "partType": "PORK_HAM", "weight": 12.5}
 * <br>
 * Straight onto a tray: add "trayId": 150010
 */
public record CreatePartRequest(@NotNull Integer animalId, @NotNull PartType partType,
                                @NotNull @Positive Float weight, Integer trayId)
{
}
