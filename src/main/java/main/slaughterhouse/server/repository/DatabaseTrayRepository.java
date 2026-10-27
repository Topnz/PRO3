package main.slaughterhouse.server.repository;

import main.slaughterhouse.dao.TrayDAO;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * {@link TrayRepository} on top of the {@link TrayDAO}.
 * Database errors are thrown as {@link RepositoryException}.
 */
@Repository
public class DatabaseTrayRepository implements TrayRepository
{
  private final TrayDAO trayDAO;

  public DatabaseTrayRepository(TrayDAO trayDAO)
  {
    this.trayDAO = trayDAO;
  }

  //Create

  @Override
  public Tray createTray(Tray tray)
  {
    try
    {
      int trayId = trayDAO.create(tray);
      return trayDAO.getById(trayId).orElseThrow();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not create tray", e);
    }
  }

  //Read

  @Override
  public Optional<Tray> findTrayById(int id)
  {
    try
    {
      return trayDAO.getById(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read tray " + id, e);
    }
  }

  @Override
  public List<Tray> findAll()
  {
    try
    {
      return trayDAO.getAll();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read trays", e);
    }
  }

  @Override
  public List<Tray> findByPartType(PartType partType)
  {
    try
    {
      return trayDAO.getTraysByPartType(partType);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read trays for " + partType, e);
    }
  }

  //Delete

  @Override
  public void deleteTray(int id)
  {
    try
    {
      if (trayDAO.getById(id).isEmpty())
      {
        throw new NoSuchElementException("No tray with id " + id);
      }
      trayDAO.delete(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not delete tray " + id, e);
    }
  }
}
