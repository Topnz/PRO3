package main.slaughterhouse.server.repository;

import main.slaughterhouse.domain.Animal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Access to the animals in the slaughterhouse, used by the web API.
 * <p>
 * All ranges are inclusive in both ends. Finders return an empty list when
 * nothing matches - never null.
 */
public interface AnimalRepository
{
  //Create

  /**
   * Saves a new animal. If its id is 0 the database chooses one.
   *
   * @param animal the animal to save, with arrival time set
   * @return the saved animal, with its id set
   */
  Animal createAnimal(Animal animal);

  //Read

  /**
   * Returns one page of all animals, ordered by id.
   *
   * @param page the page number, starting at 0
   * @param size the number of animals per page
   * @return the animals on that page - empty if the page is past the end
   */
  List<Animal> findAll(int page, int size);

  /**
   * @param id the id of the animal
   * @return the animal, or empty if no animal has that id
   */
  Optional<Animal> findAnimalById(int id);

  /**
   * @param species the species name, e.g. "PIG" (see AnimalType)
   * @return all animals of that species
   */
  List<Animal> findBySpecies(String species);

  /**
   * @param origin the country the animal comes from, e.g. "Uruguay"
   * @return all animals from that country
   */
  List<Animal> findByOrigin(String origin);

  /**
   * @param lowerWeight the minimum weight in kg
   * @param higherWeight the maximum weight in kg
   * @return all animals weighing between the two values
   */
  List<Animal> findByWeightRange(int lowerWeight, int higherWeight);

  /**
   * @param lowerDate the earliest arrival time
   * @param upperDate the latest arrival time
   * @return all animals that arrived in the period
   */
  List<Animal> findByArrivalTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate);

  /**
   * Animals that have not been registered yet are never included.
   *
   * @param lowerDate the earliest registration time
   * @param upperDate the latest registration time
   * @return all animals registered in the period
   */
  List<Animal> findByRegistrationTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate);

  /**
   * @param origin the country the animal comes from, e.g. "Uruguay"
   * @param lowerDate the earliest arrival time
   * @param upperDate the latest arrival time
   * @return all animals from that country that arrived in the period
   */
  List<Animal> findByOriginAndTimeRange(String origin, LocalDateTime lowerDate, LocalDateTime upperDate);

  /**
   * @param species the species name, e.g. "PIG" (see AnimalType)
   * @param lowerDate the earliest arrival time
   * @param upperDate the latest arrival time
   * @return all animals of that species that arrived in the period
   */
  List<Animal> findBySpeciesAndTimeRange(String species, LocalDateTime lowerDate, LocalDateTime upperDate);

  //Update

  /**
   * Replaces the stored data of an existing animal, found by its id.
   *
   * @param animal the animal with the new values
   * @return the updated animal
   */
  Animal updateAnimal(Animal animal);

  //Delete

  /**
   * Deletes an animal.
   *
   * @param id the id of the animal to delete
   * @return the animal as it was before it was deleted
   */
  Animal deleteAnimal(int id);

}
