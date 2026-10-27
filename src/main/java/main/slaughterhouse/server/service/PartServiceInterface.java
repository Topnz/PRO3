package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;

import java.util.List;
import java.util.Optional;

/**
 * Business logic for parts (station 2), between the web API controller and
 * the part repository.
 * <p>
 * Invalid input gives an IllegalArgumentException (HTTP 400), an unknown id a
 * NoSuchElementException (404) and a broken business rule a
 * {@link BusinessRuleException} (409), e.g. a part type that does not belong
 * to the animal's species, or a tray that would become too heavy.
 */
public interface PartServiceInterface
{
  //Create

  /**
   * Registers a part cut from an animal, with registration time now.
   *
   * @param trayId the tray to put the part on right away - null for none
   */
  Part registerPart(int animalId, PartType partType, float weight, Integer trayId);

  //Read
  Optional<Part> findPartById(int id);
  List<Part> findByAnimalId(int animalId);
  List<Part> findByTrayId(int trayId);

  //Update

  /**
   * Puts the part on the tray, taking it off any tray it was on.
   */
  Part putPartInTray(int partId, int trayId);

  /**
   * Takes the part off its tray. A part that is not on a tray is left as it is.
   */
  Part removePartFromTray(int partId);

  //Delete
  void deletePart(int id);
}
