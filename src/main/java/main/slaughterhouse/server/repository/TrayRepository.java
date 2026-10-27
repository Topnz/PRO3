package main.slaughterhouse.server.repository;

import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;

import java.util.List;
import java.util.Optional;

/**
 * Access to the trays in the slaughterhouse, used by the web API.
 * <p>
 * Finders return an empty list when nothing matches - never null.
 */
public interface TrayRepository
{
  //Create

  /**
   * Saves a new, empty tray. If its id is 0 the database chooses one.
   *
   * @return the tray as saved, with its id
   */
  Tray createTray(Tray tray);

  //Read
  Optional<Tray> findTrayById(int id);
  List<Tray> findAll();
  List<Tray> findByPartType(PartType partType);

  //Delete

  /**
   * @throws java.util.NoSuchElementException if no tray has the id
   */
  void deleteTray(int id);
}
