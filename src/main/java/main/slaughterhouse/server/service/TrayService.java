package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.repository.TrayRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Checks the input and passes the calls on to the {@link TrayRepository}.
 * <p>
 * Invalid input gives an IllegalArgumentException (HTTP 400), an unknown id a
 * NoSuchElementException (404) and a broken business rule a
 * {@link BusinessRuleException} (409).
 */
@Service
public class TrayService implements TrayServiceInterface
{
  private final TrayRepository trayRepository;

  public TrayService(TrayRepository trayRepository)
  {
    this.trayRepository = trayRepository;
  }

  //Create

  /**
   * Creates an empty tray with an id chosen by the database.
   */
  @Override
  public Tray createTray(float maxWeight, PartType partType)
  {
    if (maxWeight <= 0)
    {
      throw new IllegalArgumentException("maxWeight must be more than 0");
    }
    if (partType == null)
    {
      throw new IllegalArgumentException("partType is required");
    }

    return trayRepository.createTray(new Tray(0, maxWeight, partType));
  }

  //Read

  @Override
  public Optional<Tray> findTrayById(int id)
  {
    return trayRepository.findTrayById(id);
  }

  @Override
  public List<Tray> findAll()
  {
    return trayRepository.findAll();
  }

  @Override
  public List<Tray> findByPartType(PartType partType)
  {
    if (partType == null)
    {
      throw new IllegalArgumentException("partType is required");
    }
    return trayRepository.findByPartType(partType);
  }

  //Delete

  /**
   * Only an empty tray can be deleted - otherwise its parts would silently
   * lose their tray. A tray packed into a product is kept by the database.
   */
  @Override
  public void deleteTray(int id)
  {
    Tray tray = trayRepository.findTrayById(id)
        .orElseThrow(() -> new NoSuchElementException("No tray with id " + id));
    if (tray.getAmountOfParts() > 0)
    {
      throw new BusinessRuleException("Tray " + id + " still has " + tray.getAmountOfParts()
          + " parts - take them off first");
    }

    trayRepository.deleteTray(id);
  }
}
