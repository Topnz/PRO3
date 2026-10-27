package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import main.slaughterhouse.domain.PartType;

/**
 * Body of POST /api/trays. The database chooses the id, and the tray starts empty.
 * <p>
 * {"maxWeight": 40, "partType": "PORK_HAM"}
 */
public record CreateTrayRequest(@NotNull @Positive Float maxWeight, @NotNull PartType partType)
{
}
