package main.slaughterhouse.server.service;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.server.repository.AnimalRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * Checks the input and passes the calls on to the {@link AnimalRepository}.
 * <p>
 * Invalid input gives an IllegalArgumentException (HTTP 400 in the controller).
 * An unknown id on update/delete gives a NoSuchElementException (HTTP 404) from
 * the repository. Times are UTC.
 */
@Service
public class AnimalService implements AnimalServiceInterface
{
  private final AnimalRepository animalRepository;

  public AnimalService(AnimalRepository animalRepository)
  {
    this.animalRepository = animalRepository;
  }

  //Create

  /**
   * Creates an animal with an id chosen by the database.
   * <p>
   * With a species the animal is registered right away (registration time =
   * now) and must have a weight. Without a species it has only arrived, and
   * the weight must be 0 until it is registered.
   */
  @Override
  public Animal createAnimal(DateTime arrivalTime,
      AnimalType species,
      float weight,
      String origin)
  {
    if (arrivalTime == null)
    {
      throw new IllegalArgumentException("arrivalTime is required");
    }
    DateTime now = now();
    if (toLocalDateTime(arrivalTime).isAfter(toLocalDateTime(now)))
    {
      throw new IllegalArgumentException("arrivalTime cannot be in the future");
    }
    if (species == null && weight != 0)
    {
      throw new IllegalArgumentException("An animal must be registered with a species to have a weight");
    }
    if (species != null && weight <= 0)
    {
      throw new IllegalArgumentException("weight must be more than 0");
    }

    Animal animal = new Animal();
    animal.setArrivalTime(arrivalTime);
    animal.setSpecies(species);
    animal.setWeight(weight);
    animal.setOrigin(blankToNull(origin));
    if (species != null)
    {
      animal.setRegistrationTime(now);
    }

    return animalRepository.createAnimal(animal);
  }

  //Read

  @Override
  public List<Animal> findAll(int page, int size)
  {
    if (page < 0)
    {
      throw new IllegalArgumentException("page must be 0 or more");
    }
    if (size < 1)
    {
      throw new IllegalArgumentException("size must be 1 or more");
    }
    return animalRepository.findAll(page, size);
  }

  @Override
  public Optional<Animal> findAnimalById(int id)
  {
    return animalRepository.findAnimalById(id);
  }

  @Override
  public List<Animal> findBySpecies(String species)
  {
    return animalRepository.findBySpecies(requireText(species, "species"));
  }

  @Override
  public List<Animal> findByOrigin(String origin)
  {
    return animalRepository.findByOrigin(requireText(origin, "origin"));
  }

  @Override
  public List<Animal> findByWeightRange(int lowerWeight, int higherWeight)
  {
    if (lowerWeight < 0)
    {
      throw new IllegalArgumentException("lowerWeight must be 0 or more");
    }
    if (lowerWeight > higherWeight)
    {
      throw new IllegalArgumentException("lowerWeight cannot be more than higherWeight");
    }
    return animalRepository.findByWeightRange(lowerWeight, higherWeight);
  }

  @Override
  public List<Animal> findByArrivalTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate)
  {
    requireRange(lowerDate, upperDate);
    return animalRepository.findByArrivalTimeRange(lowerDate, upperDate);
  }

  @Override
  public List<Animal> findByRegistrationTimeRange(LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    requireRange(lowerDate, upperDate);
    return animalRepository.findByRegistrationTimeRange(lowerDate, upperDate);
  }

  @Override
  public List<Animal> findByOriginAndTimeRange(String origin, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    requireRange(lowerDate, upperDate);
    return animalRepository.findByOriginAndTimeRange(requireText(origin, "origin"),
        lowerDate, upperDate);
  }

  @Override
  public List<Animal> findBySpeciesAndTimeRange(String species, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    requireRange(lowerDate, upperDate);
    return animalRepository.findBySpeciesAndTimeRange(requireText(species, "species"),
        lowerDate, upperDate);
  }

  //Update

  /**
   * Replaces the animal's data. Registering it (species + weight) without a
   * registration time sets the registration time to now.
   */
  @Override
  public Animal updateAnimal(Animal animal)
  {
    if (animal == null)
    {
      throw new IllegalArgumentException("animal is required");
    }
    if (animal.getArrivalTime() == null)
    {
      throw new IllegalArgumentException("arrivalTime is required");
    }
    if (animal.getWeight() < 0)
    {
      throw new IllegalArgumentException("weight cannot be negative");
    }
    if (animal.getSpecies() != null && animal.getRegistrationTime() == null)
    {
      animal.setRegistrationTime(now());
    }
    if (animal.getRegistrationTime() != null && toLocalDateTime(animal.getRegistrationTime())
        .isBefore(toLocalDateTime(animal.getArrivalTime())))
    {
      throw new IllegalArgumentException("registrationTime cannot be before arrivalTime");
    }
    animal.setOrigin(blankToNull(animal.getOrigin()));

    return animalRepository.updateAnimal(animal);
  }

  //Delete

  @Override
  public void deleteAnimal(int id)
  {
    animalRepository.deleteAnimal(id);
  }

  //Helpers

  private static String requireText(String value, String name)
  {
    if (value == null || value.isBlank())
    {
      throw new IllegalArgumentException(name + " is required");
    }
    return value.trim();
  }

  private static String blankToNull(String value)
  {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static void requireRange(LocalDateTime lowerDate, LocalDateTime upperDate)
  {
    if (lowerDate == null || upperDate == null)
    {
      throw new IllegalArgumentException("Both ends of the time range are required");
    }
    if (lowerDate.isAfter(upperDate))
    {
      throw new IllegalArgumentException("The start of the time range cannot be after the end");
    }
  }

  private static DateTime now()
  {
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    return DateTime.newBuilder()
        .setYear(now.getYear())
        .setMonth(now.getMonthValue())
        .setDay(now.getDayOfMonth())
        .setHours(now.getHour())
        .setMinutes(now.getMinute())
        .setSeconds(now.getSecond())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }

  /**
   * Reads the date and time fields as they are; all times here are UTC.
   */
  private static LocalDateTime toLocalDateTime(DateTime time)
  {
    return LocalDateTime.of(time.getYear(), time.getMonth(), time.getDay(),
        time.getHours(), time.getMinutes(), time.getSeconds(), time.getNanos());
  }
}
