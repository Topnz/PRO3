package main.slaughterhouse.server.Services;

import main.slaughterhouse.domain.Animal;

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
  Animal createAnimal(Animal animal);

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
  Animal deleteAnimal(int id);
}
