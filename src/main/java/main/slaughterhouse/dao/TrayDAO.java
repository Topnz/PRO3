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

  /**
   * Puts the part on the tray only if the tray's total weight stays within its
   * max weight. The tray row is locked while checking, so two parts put on the
   * same tray at the same time cannot both squeeze in.
   *
   * @return true if the part was put on the tray, false if it did not fit
   */
  boolean addPartToTrayIfItFits(int trayId, int partId) throws SQLException;

  void removePartFromTray(int trayId, int partId) throws SQLException;
}