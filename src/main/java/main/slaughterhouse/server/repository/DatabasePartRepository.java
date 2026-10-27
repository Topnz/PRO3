package main.slaughterhouse.server.repository;

import main.slaughterhouse.dao.PartDAO;
import main.slaughterhouse.dao.TrayDAO;
import main.slaughterhouse.domain.Part;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * {@link PartRepository} on top of the {@link PartDAO}, and the {@link TrayDAO}
 * for moving parts on and off trays.
 * Database errors are thrown as {@link RepositoryException}.
 */
@Repository
public class DatabasePartRepository implements PartRepository
{
  private final PartDAO partDAO;
  private final TrayDAO trayDAO;

  public DatabasePartRepository(PartDAO partDAO, TrayDAO trayDAO)
  {
    this.partDAO = partDAO;
    this.trayDAO = trayDAO;
  }

  //Create

  @Override
  public Part createPart(Part part)
  {
    try
    {
      int partId = partDAO.create(part);
      return partDAO.getById(partId).orElseThrow();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not create part", e);
    }
  }

  //Read

  @Override
  public Optional<Part> findPartById(int id)
  {
    try
    {
      return partDAO.getById(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read part " + id, e);
    }
  }

  @Override
  public List<Part> findByAnimalId(int animalId)
  {
    try
    {
      return partDAO.getPartsByAnimalId(animalId);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read parts of animal " + animalId, e);
    }
  }

  @Override
  public List<Part> findByTrayId(int trayId)
  {
    try
    {
      return partDAO.getPartsByTrayId(trayId);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read parts on tray " + trayId, e);
    }
  }

  //Update

  @Override
  public boolean putPartInTrayIfItFits(int partId, int trayId)
  {
    try
    {
      return trayDAO.addPartToTrayIfItFits(trayId, partId);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not put part " + partId + " on tray " + trayId, e);
    }
  }

  @Override
  public void removePartFromTray(int partId, int trayId)
  {
    try
    {
      trayDAO.removePartFromTray(trayId, partId);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not take part " + partId + " off its tray", e);
    }
  }

  //Delete

  @Override
  public void deletePart(int id)
  {
    try
    {
      if (partDAO.getById(id).isEmpty())
      {
        throw new NoSuchElementException("No part with id " + id);
      }
      partDAO.delete(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not delete part " + id, e);
    }
  }
}
