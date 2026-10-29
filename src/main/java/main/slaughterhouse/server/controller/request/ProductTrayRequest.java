package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * A tray used when creating a product.
 * Specifies the tray and the number of parts taken from it.
 */
public record ProductTrayRequest(
    @NotNull @Positive Integer trayId,
    @NotNull @Positive Integer quantity)
{
}