package main.slaughterhouse.server.service;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.repository.AnimalRepository;
import main.slaughterhouse.server.repository.PartRepository;
import main.slaughterhouse.server.repository.TrayRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/**
 * Station 2: registers the parts an animal is cut into and moves them on and
 * off trays, checking the rules the database does not:
 * <ul>
 *   <li>the animal must be registered (have a species and a weight)</li>
 *   <li>the part type must come from the animal's species</li>
 *   <li>all parts of an animal together cannot weigh more than the animal</li>
 *   <li>a part only goes on a tray for its own part type</li>
 *   <li>a tray cannot hold more than its max weight</li>
 *   <li>a part on a tray cannot be deleted - take it off first</li>
 * </ul>
 * Invalid input gives an IllegalArgumentException (HTTP 400), an unknown id a
 * NoSuchElementException (404) and a broken rule a {@link BusinessRuleException}
 * (409). Times are UTC.
 */
@Service
public class PartService implements PartServiceInterface
{
  private final PartRepository partRepository;
  private final TrayRepository trayRepository;
  private final AnimalRepository animalRepository;

  public PartService(PartRepository partRepository, TrayRepository trayRepository,
      AnimalRepository animalRepository)
  {
    this.partRepository = partRepository;
    this.trayRepository = trayRepository;
    this.animalRepository = animalRepository;
  }

  //Create

  @Override
  public Part registerPart(int animalId, PartType partType, float weight, Integer trayId)
  {
    if (partType == null)
    {
      throw new IllegalArgumentException("partType is required");
    }
    if (weight <= 0)
    {
      throw new IllegalArgumentException("weight must be more than 0");
    }

    Animal animal = animalRepository.findAnimalById(animalId)
        .orElseThrow(() -> new NoSuchElementException("No animal with id " + animalId));
    if (animal.getSpecies() == null)
    {
      throw new BusinessRuleException("Animal " + animalId
          + " is not registered yet and cannot be cut into parts");
    }
    if (partType.getAnimalType() != animal.getSpecies())
    {
      throw new BusinessRuleException(partType + " does not come from a " + animal.getSpecies());
    }
    float partsWeight = (float) partRepository.findByAnimalId(animalId).stream()
        .mapToDouble(Part::getPartWeight).sum();
    if (partsWeight + weight > animal.getWeight())
    {
      throw new BusinessRuleException("The parts of animal " + animalId + " would weigh "
          + (partsWeight + weight) + " kg, more than the animal's " + animal.getWeight() + " kg");
    }

    // Check the tray before saving, so a bad tray does not leave a part behind.
    Tray tray = trayId == null ? null : findTray(trayId);
    if (tray != null)
    {
      checkPartFitsTray(partType, weight, tray);
    }

    Part part = partRepository.createPart(new Part(0, animalId, weight, partType, now()));
    if (tray == null)
    {
      return part;
    }
    if (!partRepository.putPartInTrayIfItFits(part.getPartId(), trayId))
    {
      // Another part filled the tray in the meantime.
      partRepository.deletePart(part.getPartId());
      throw trayFull(tray, weight);
    }
    return findPart(part.getPartId());
  }

  //Read

  @Override
  public Optional<Part> findPartById(int id)
  {
    return partRepository.findPartById(id);
  }

  @Override
  public List<Part> findByAnimalId(int animalId)
  {
    return partRepository.findByAnimalId(animalId);
  }

  @Override
  public List<Part> findByTrayId(int trayId)
  {
    return partRepository.findByTrayId(trayId);
  }

  //Update

  @Override
  public Part putPartInTray(int partId, int trayId)
  {
    Part part = findPart(partId);
    Tray tray = findTray(trayId);
    if (Objects.equals(part.getTrayId(), trayId))
    {
      return part;
    }
    checkPartFitsTray(part.getPartType(), part.getPartWeight(), tray);

    if (!partRepository.putPartInTrayIfItFits(partId, trayId))
    {
      throw trayFull(tray, part.getPartWeight());
    }
    return findPart(partId);
  }

  @Override
  public Part removePartFromTray(int partId)
  {
    Part part = findPart(partId);
    if (part.getTrayId() == null)
    {
      return part;
    }

    partRepository.removePartFromTray(partId, part.getTrayId());
    return findPart(partId);
  }

  //Delete

  @Override
  public void deletePart(int id)
  {
    Part part = findPart(id);
    if (part.getTrayId() != null)
    {
      throw new BusinessRuleException("Part " + id + " lies on tray " + part.getTrayId()
          + " - take it off first");
    }

    partRepository.deletePart(id);
  }

  // --------------------------------------------------------------- Helpers

  private Part findPart(int partId)
  {
    return partRepository.findPartById(partId)
        .orElseThrow(() -> new NoSuchElementException("No part with id " + partId));
  }

  private Tray findTray(int trayId)
  {
    return trayRepository.findTrayById(trayId)
        .orElseThrow(() -> new NoSuchElementException("No tray with id " + trayId));
  }

  /**
   * Gives a clear message before trying. The repository checks the weight
   * again while the tray is locked, in case another part got there first.
   */
  private static void checkPartFitsTray(PartType partType, float weight, Tray tray)
  {
    if (tray.getPartType() != partType)
    {
      throw new BusinessRuleException("Tray " + tray.getTrayId() + " is for "
          + tray.getPartType() + ", not " + partType);
    }
    if (tray.getCurrentWeight() + weight > tray.getMaxWeight())
    {
      throw trayFull(tray, weight);
    }
  }

  private static BusinessRuleException trayFull(Tray tray, float weight)
  {
    return new BusinessRuleException("A part of " + weight + " kg does not fit on tray "
        + tray.getTrayId() + " (" + tray.getCurrentWeight() + " of " + tray.getMaxWeight()
        + " kg used)");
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
}
