package main.slaughterhouse.dao;

import main.slaughterhouse.domain.Part;

import java.sql.SQLException;
import java.util.List;

public interface PartDAO extends DAO<Part>
{
  List<Part> getPartsByAnimalId(int animalId) throws SQLException;

  List<Part> getPartsByTrayId(int trayId) throws SQLException;
}