package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.repository.TrayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the rules in {@link TrayService}. The repository is a mock.
 */
@ExtendWith(MockitoExtension.class)
class TrayServiceTest
{
  @Mock private TrayRepository trayRepository;

  private TrayService trayService;

  @BeforeEach
  void setUp()
  {
    trayService = new TrayService(trayRepository);
  }

  @Test
  void trayIsCreatedEmptyWithGeneratedId()
  {
    when(trayRepository.createTray(any())).thenReturn(new Tray(7, 40f, PartType.PORK_HAM));

    assertEquals(7, trayService.createTray(40f, PartType.PORK_HAM).getTrayId());

    ArgumentCaptor<Tray> saved = ArgumentCaptor.forClass(Tray.class);
    verify(trayRepository).createTray(saved.capture());
    assertEquals(0, saved.getValue().getTrayId());
    assertEquals(40f, saved.getValue().getMaxWeight());
    assertEquals(PartType.PORK_HAM, saved.getValue().getPartType());
    assertEquals(0, saved.getValue().getAmountOfParts());
  }

  @Test
  void invalidTrayIsInvalidInput()
  {
    assertThrows(IllegalArgumentException.class, () -> trayService.createTray(0f, PartType.PORK_HAM));
    assertThrows(IllegalArgumentException.class, () -> trayService.createTray(40f, null));
    verify(trayRepository, never()).createTray(any());
  }

  @Test
  void emptyTrayIsDeleted()
  {
    when(trayRepository.findTrayById(7)).thenReturn(Optional.of(new Tray(7, 40f, PartType.PORK_HAM)));

    trayService.deleteTray(7);

    verify(trayRepository).deleteTray(7);
  }

  @Test
  void trayWithPartsCannotBeDeleted()
  {
    Tray tray = new Tray(7, 40f, PartType.PORK_HAM);
    tray.addPart(new Part(11, 1, 12.5f, PartType.PORK_HAM, null));
    when(trayRepository.findTrayById(7)).thenReturn(Optional.of(tray));

    assertThrows(BusinessRuleException.class, () -> trayService.deleteTray(7));
    verify(trayRepository, never()).deleteTray(anyInt());
  }

  @Test
  void deletingUnknownTrayIsNotFound()
  {
    when(trayRepository.findTrayById(anyInt())).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> trayService.deleteTray(999));
  }
}
