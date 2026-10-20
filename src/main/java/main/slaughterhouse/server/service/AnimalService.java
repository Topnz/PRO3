package main.slaughterhouse.server.service;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.server.repository.AnimalRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AnimalService implements AnimalServiceInterface
{
  private final AnimalRepository animalRepository;

  public AnimalService(AnimalRepository animalRepository)
  {
    this.animalRepository = animalRepository;
  }

  //Create

  @Override
  public Animal createAnimal(DateTime arrivalTime,
      AnimalType species,
      float weight,
      String origin)
  {
    // TODO
    return null;
  }

  //Read

  @Override
  public List<Animal> findAll(int page, int size)
  {
    // TODO
    return null;
  }

  @Override
  public Optional<Animal> findAnimalById(int id)
  {
    // TODO
    return Optional.empty();
  }

  @Override
  public List<Animal> findBySpecies(String species)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findByOrigin(String origin)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findByWeightRange(int lowerWeight, int higherWeight)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findByArrivalTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findByRegistrationTimeRange(LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findByOriginAndTimeRange(String origin, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    // TODO
    return null;
  }

  @Override
  public List<Animal> findBySpeciesAndTimeRange(String species, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    // TODO
    return null;
  }

  //Update

  @Override
  public Animal updateAnimal(Animal animal)
  {
    // TODO
    return null;
  }

  //Delete

  @Override
  public void deleteAnimal(int id)
  {

  }
}
