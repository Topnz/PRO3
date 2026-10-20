package main.slaughterhouse.server.service;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Business logic for animals, between the web API controller and the
 * {@link main.slaughterhouse.server.repository.AnimalRepository}.
 * See the repository for what each method returns.
 */
public interface AnimalServiceInterface
{
  //Create
  Animal createAnimal(
      DateTime arrivalTime,
      AnimalType species,
      float weight,
      String origin);

  //Read
  List<Animal> findAll(int page, int size);
  Optional<Animal> findAnimalById(int id);
  List<Animal> findBySpecies(String species);
  List<Animal> findByOrigin(String origin);
  List<Animal> findByWeightRange(int lowerWeight, int higherWeight);
  List<Animal> findByArrivalTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate);
  List<Animal> findByRegistrationTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate);
  List<Animal> findByOriginAndTimeRange(String origin, LocalDateTime lowerDate, LocalDateTime upperDate);
  List<Animal> findBySpeciesAndTimeRange(String species, LocalDateTime lowerDate, LocalDateTime upperDate);

  //Update
  Animal updateAnimal(Animal animal);

  //Delete
 void deleteAnimal(int id);
}
