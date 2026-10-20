package main.slaughterhouse.server.repository;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * {@link AnimalRepository} on top of the {@link AnimalDAO}, so the web API and
 * the gRPC server share the same database code.
 * <p>
 * Times from the API are read as UTC, like the times the DAOs return.
 * Database errors are thrown as {@link RepositoryException}.
 */
@Repository
public class DatabaseAnimalRepository implements AnimalRepository
{
  private final AnimalDAO animalDAO;

  public DatabaseAnimalRepository(AnimalDAO animalDAO)
  {
    this.animalDAO = animalDAO;
  }

  //Create

  @Override
  public Animal createAnimal(Animal animal)
  {
    try
    {
      int animalId = animalDAO.create(animal);
      // Read back what was saved, e.g. the country's real name for "uy".
      return animalDAO.getById(animalId).orElseThrow();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not create animal " + animal.getAnimalId(), e);
    }
  }

  //Read

  @Override
  public List<Animal> findAll(int page, int size)
  {
    if (page < 0 || size < 1)
    {
      throw new IllegalArgumentException("page must be 0 or more and size 1 or more");
    }

    try
    {
      return animalDAO.getPage(size, page * size);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals", e);
    }
  }

  @Override
  public Optional<Animal> findAnimalById(int id)
  {
    try
    {
      return animalDAO.getById(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animal " + id, e);
    }
  }

  @Override
  public List<Animal> findBySpecies(String species)
  {
    try
    {
      return animalDAO.getBySpecies(toAnimalType(species));
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals of species " + species, e);
    }
  }

  @Override
  public List<Animal> findByOrigin(String origin)
  {
    try
    {
      return animalDAO.getByOrigin(origin);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals from " + origin, e);
    }
  }

  @Override
  public List<Animal> findByWeightRange(int lowerWeight, int higherWeight)
  {
    try
    {
      return animalDAO.getByWeightRange(lowerWeight, higherWeight);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals by weight", e);
    }
  }

  @Override
  public List<Animal> findByArrivalTimeRange(LocalDateTime lowerDate, LocalDateTime upperDate)
  {
    try
    {
      return animalDAO.getByArrivalTimeRange(toDateTime(lowerDate), toDateTime(upperDate));
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals by arrival time", e);
    }
  }

  @Override
  public List<Animal> findByRegistrationTimeRange(LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    try
    {
      return animalDAO.getByRegistrationTimeRange(toDateTime(lowerDate), toDateTime(upperDate));
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals by registration time", e);
    }
  }

  @Override
  public List<Animal> findByOriginAndTimeRange(String origin, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    try
    {
      return animalDAO.getByOriginAndArrivalTimeRange(origin, toDateTime(lowerDate),
          toDateTime(upperDate));
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals from " + origin, e);
    }
  }

  @Override
  public List<Animal> findBySpeciesAndTimeRange(String species, LocalDateTime lowerDate,
      LocalDateTime upperDate)
  {
    try
    {
      return animalDAO.getBySpeciesAndArrivalTimeRange(toAnimalType(species),
          toDateTime(lowerDate), toDateTime(upperDate));
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read animals of species " + species, e);
    }
  }

  //Update

  /**
   * @throws NoSuchElementException if no animal has the id
   */
  @Override
  public Animal updateAnimal(Animal animal)
  {
    try
    {
      if (animalDAO.getById(animal.getAnimalId()).isEmpty())
      {
        throw new NoSuchElementException("No animal with id " + animal.getAnimalId());
      }
      animalDAO.update(animal);
      // Read back what was saved, e.g. the country's real name for "uy".
      return animalDAO.getById(animal.getAnimalId()).orElseThrow();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not update animal " + animal.getAnimalId(), e);
    }
  }

  //Delete

  /**
   * An animal that has been cut into parts cannot be deleted - the parts
   * still point to it - and gives a RepositoryException.
   *
   * @throws NoSuchElementException if no animal has the id
   */
  @Override
  public Animal deleteAnimal(int id)
  {
    try
    {
      Animal animal = animalDAO.getById(id)
          .orElseThrow(() -> new NoSuchElementException("No animal with id " + id));
      animalDAO.delete(id);
      return animal;
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not delete animal " + id, e);
    }
  }

  //Helpers

  /**
   * @throws IllegalArgumentException if the name is not an AnimalType
   */
  private static AnimalType toAnimalType(String species)
  {
    try
    {
      return AnimalType.valueOf(species.trim().toUpperCase());
    }
    catch (IllegalArgumentException | NullPointerException e)
    {
      throw new IllegalArgumentException("Unknown species: " + species);
    }
  }

  private static DateTime toDateTime(LocalDateTime time)
  {
    return DateTime.newBuilder()
        .setYear(time.getYear())
        .setMonth(time.getMonthValue())
        .setDay(time.getDayOfMonth())
        .setHours(time.getHour())
        .setMinutes(time.getMinute())
        .setSeconds(time.getSecond())
        .setNanos(time.getNano())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}
