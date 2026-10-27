package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.repository.AnimalRepository;
import main.slaughterhouse.server.repository.PartRepository;
import main.slaughterhouse.server.repository.TrayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the station 2 rules in {@link PartService}. The repositories are
 * mocks, so no database is needed.
 */
@ExtendWith(MockitoExtension.class)
class PartServiceTest
{
  private static final int PIG = 1;
  private static final int UNREGISTERED = 2;
  private static final int HAM_TRAY = 7;
  private static final int NEW_PART = 11;

  @Mock private PartRepository partRepository;
  @Mock private TrayRepository trayRepository;
  @Mock private AnimalRepository animalRepository;

  private PartService partService;

  @BeforeEach
  void setUp()
  {
    partService = new PartService(partRepository, trayRepository, animalRepository);
  }

  // --------------------------------------------------------------- Register

  @Test
  void partIsRegisteredWithRegistrationTime()
  {
    givenPig();
    when(partRepository.createPart(any())).thenReturn(part(NEW_PART, 12.5f, null));

    Part part = partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, null);

    assertEquals(NEW_PART, part.getPartId());
    ArgumentCaptor<Part> saved = ArgumentCaptor.forClass(Part.class);
    verify(partRepository).createPart(saved.capture());
    assertEquals(PIG, saved.getValue().getAnimalId());
    assertEquals(PartType.PORK_HAM, saved.getValue().getPartType());
    assertEquals(12.5f, saved.getValue().getPartWeight());
    assertNotNull(saved.getValue().getRegistrationTime());
    verify(partRepository, never()).putPartInTrayIfItFits(anyInt(), anyInt());
  }

  @Test
  void partIsRegisteredStraightOntoATray()
  {
    givenPig();
    givenHamTray(10f);
    when(partRepository.createPart(any())).thenReturn(part(NEW_PART, 12.5f, null));
    when(partRepository.putPartInTrayIfItFits(NEW_PART, HAM_TRAY)).thenReturn(true);
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, HAM_TRAY)));

    Part part = partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, HAM_TRAY);

    assertEquals(HAM_TRAY, part.getTrayId());
  }

  @Test
  void unknownAnimalIsNotFound()
  {
    when(animalRepository.findAnimalById(anyInt())).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class,
        () -> partService.registerPart(999, PartType.PORK_HAM, 12.5f, null));
  }

  @Test
  void unregisteredAnimalCannotBeCut()
  {
    Animal animal = new Animal();
    animal.setAnimalId(UNREGISTERED);
    when(animalRepository.findAnimalById(UNREGISTERED)).thenReturn(Optional.of(animal));

    assertRuleBroken(() -> partService.registerPart(UNREGISTERED, PartType.PORK_HAM, 12.5f, null));
  }

  @Test
  void partTypeMustComeFromTheAnimalsSpecies()
  {
    givenPig();

    assertRuleBroken(() -> partService.registerPart(PIG, PartType.BEEF_RIB, 12.5f, null));
  }

  @Test
  void partsCannotWeighMoreThanTheAnimal()
  {
    givenPig(); // 110 kg
    when(partRepository.findByAnimalId(PIG)).thenReturn(List.of(part(3, 100f, null)));

    assertRuleBroken(() -> partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, null));
  }

  @Test
  void invalidWeightOrMissingPartTypeIsInvalidInput()
  {
    assertThrows(IllegalArgumentException.class,
        () -> partService.registerPart(PIG, PartType.PORK_HAM, 0f, null));
    assertThrows(IllegalArgumentException.class,
        () -> partService.registerPart(PIG, null, 12.5f, null));
  }

  @Test
  void partOnFullTrayIsNotSaved()
  {
    givenPig();
    givenHamTray(35f); // 35 of 40 kg used

    assertRuleBroken(() -> partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, HAM_TRAY));
    verify(partRepository, never()).createPart(any());
  }

  @Test
  void partOnTrayForAnotherTypeIsNotSaved()
  {
    givenPig();
    when(trayRepository.findTrayById(8)).thenReturn(Optional.of(new Tray(8, 40f, PartType.PORK_LOIN)));

    assertRuleBroken(() -> partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, 8));
    verify(partRepository, never()).createPart(any());
  }

  @Test
  void partIsRemovedAgainWhenTrayFilledUpInTheMeantime()
  {
    givenPig();
    givenHamTray(10f);
    when(partRepository.createPart(any())).thenReturn(part(NEW_PART, 12.5f, null));
    when(partRepository.putPartInTrayIfItFits(NEW_PART, HAM_TRAY)).thenReturn(false);

    assertRuleBroken(() -> partService.registerPart(PIG, PartType.PORK_HAM, 12.5f, HAM_TRAY));
    verify(partRepository).deletePart(NEW_PART);
  }

  // ------------------------------------------------------------------- Move

  @Test
  void partIsPutInTray()
  {
    when(partRepository.findPartById(NEW_PART)).thenReturn(
        Optional.of(part(NEW_PART, 12.5f, null)), Optional.of(part(NEW_PART, 12.5f, HAM_TRAY)));
    givenHamTray(10f);
    when(partRepository.putPartInTrayIfItFits(NEW_PART, HAM_TRAY)).thenReturn(true);

    assertEquals(HAM_TRAY, partService.putPartInTray(NEW_PART, HAM_TRAY).getTrayId());
  }

  @Test
  void partAlreadyOnTheTrayIsLeftAlone()
  {
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, HAM_TRAY)));
    givenHamTray(39f);

    partService.putPartInTray(NEW_PART, HAM_TRAY);

    verify(partRepository, never()).putPartInTrayIfItFits(anyInt(), anyInt());
  }

  @Test
  void partThatNoLongerFitsIsConflict()
  {
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, null)));
    givenHamTray(10f);
    when(partRepository.putPartInTrayIfItFits(NEW_PART, HAM_TRAY)).thenReturn(false);

    assertRuleBroken(() -> partService.putPartInTray(NEW_PART, HAM_TRAY));
  }

  @Test
  void movingToUnknownTrayIsNotFound()
  {
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, null)));
    when(trayRepository.findTrayById(anyInt())).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> partService.putPartInTray(NEW_PART, 999));
  }

  @Test
  void partIsTakenOffItsTray()
  {
    when(partRepository.findPartById(NEW_PART)).thenReturn(
        Optional.of(part(NEW_PART, 12.5f, HAM_TRAY)), Optional.of(part(NEW_PART, 12.5f, null)));

    assertNull(partService.removePartFromTray(NEW_PART).getTrayId());
    verify(partRepository).removePartFromTray(NEW_PART, HAM_TRAY);
  }

  // ----------------------------------------------------------------- Delete

  @Test
  void partOnATrayCannotBeDeleted()
  {
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, HAM_TRAY)));

    assertRuleBroken(() -> partService.deletePart(NEW_PART));
    verify(partRepository, never()).deletePart(anyInt());
  }

  @Test
  void partWithoutTrayIsDeleted()
  {
    when(partRepository.findPartById(NEW_PART))
        .thenReturn(Optional.of(part(NEW_PART, 12.5f, null)));

    partService.deletePart(NEW_PART);

    verify(partRepository).deletePart(NEW_PART);
  }

  // --------------------------------------------------------------- Helpers

  private void givenPig()
  {
    Animal pig = new Animal();
    pig.setAnimalId(PIG);
    pig.setSpecies(AnimalType.PIG);
    pig.setWeight(110f);
    when(animalRepository.findAnimalById(PIG)).thenReturn(Optional.of(pig));
  }

  private void givenHamTray(float usedWeight)
  {
    Tray tray = new Tray(HAM_TRAY, 40f, PartType.PORK_HAM);
    tray.addPart(part(3, usedWeight, HAM_TRAY));
    when(trayRepository.findTrayById(HAM_TRAY)).thenReturn(Optional.of(tray));
  }

  private static Part part(int partId, float weight, Integer trayId)
  {
    Part part = new Part(partId, PIG, weight, PartType.PORK_HAM, null);
    part.setTrayId(trayId);
    return part;
  }

  private static void assertRuleBroken(org.junit.jupiter.api.function.Executable action)
  {
    assertThrows(BusinessRuleException.class, action);
  }
}
