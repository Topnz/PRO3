package main.slaughterhouse.server.controller.request;

import jakarta.validation.constraints.NotNull;

/**
 * Body of PUT /api/parts/{id}/tray: {"trayId": 150010}
 */
public record MovePartRequest(@NotNull Integer trayId)
{
}
