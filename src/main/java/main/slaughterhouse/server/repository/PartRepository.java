package main.slaughterhouse.server.repository;

import main.slaughterhouse.domain.Part;

import java.util.List;
import java.util.Optional;

/**
 * Access to the parts in the slaughterhouse, used by the web API.
 * <p>
 * Finders return an empty list when nothing matches - never null.
 */
public interface PartRepository
{
  //Create

  /**
   * Saves a new part, not on any tray. If its id is 0 the database chooses one.
   *
   * @return the part as saved, with its id
   */
  Part createPart(Part part);

  //Read
  Optional<Part> findPartById(int id);
  List<Part> findByAnimalId(int animalId);
  List<Part> findByTrayId(int trayId);

  //Update

  /**
   * Puts the part on the tray if the tray's max weight allows it. The check
   * and the move happen together, so two parts cannot overfill a tray.
   *
   * @return true if the part was put on the tray, false if it did not fit
   */
  boolean putPartInTrayIfItFits(int partId, int trayId);

  /**
   * Takes the part off the tray it lies on.
   */
  void removePartFromTray(int partId, int trayId);

  //Delete

  /**
   * @throws java.util.NoSuchElementException if no part has the id
   */
  void deletePart(int id);
}
