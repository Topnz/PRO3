package main.slaughterhouse.dao;

import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;

import java.sql.SQLException;
import java.util.List;

public interface TrayDAO extends DAO<Tray>
{
  List<Tray> getTraysByPartType(PartType partType) throws SQLException;

  List<Tray> getAllWithIds(List<Integer> trayIds) throws SQLException;

  void addPartToTray(int trayId, int partId) throws SQLException;

  void removePartFromTray(int trayId, int partId) throws SQLException;
}