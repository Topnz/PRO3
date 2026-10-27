package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;

import java.util.List;
import java.util.Optional;

/**
 * Business logic for trays (station 2), between the web API controller and
 * the tray repository.
 * <p>
 * Invalid input gives an IllegalArgumentException (HTTP 400), an unknown id a
 * NoSuchElementException (404) and a broken business rule a
 * {@link BusinessRuleException} (409).
 */
public interface TrayServiceInterface
{
  //Create
  Tray createTray(float maxWeight, PartType partType);

  //Read
  Optional<Tray> findTrayById(int id);
  List<Tray> findAll();
  List<Tray> findByPartType(PartType partType);

  //Delete

  /**
   * Only an empty tray can be deleted.
   */
  void deleteTray(int id);
}
