package main.slaughterhouse.server.controller.request;

import com.google.type.DateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import main.slaughterhouse.domain.AnimalType;

import java.util.Set;

public record UpdateAnimalRequest(@NotBlank int Id, @NotBlank DateTime arrivalTime, @NotNull Set<AnimalType> species,
                                  @NotBlank DateTime registrationTime, @NotNull float weight, @NotBlank String origin)
{
}
