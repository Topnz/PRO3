package main.slaughterhouse.server.controller;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.dao.DatabaseConnection;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.server.assembler.PartModelAssembler;
import main.slaughterhouse.server.assembler.TrayModelAssembler;
import main.slaughterhouse.server.repository.RepositoryException;
import main.slaughterhouse.server.service.BusinessRuleException;
import main.slaughterhouse.server.service.PartServiceInterface;
import main.slaughterhouse.server.service.TrayServiceInterface;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the /api/parts endpoints on their own: JSON in and out, links, status
 * codes and validation. The service is a mock, so no database is needed.
 */
@WebMvcTest(controllers = {PartController.class, TrayController.class})
@Import({PartModelAssembler.class, TrayModelAssembler.class})
class PartControllerTest
{
  private static final String PARTS = "/api/parts";

  @Autowired private MockMvc mockMvc;
  @MockitoBean private PartServiceInterface partService;
  @MockitoBean private TrayServiceInterface trayService;
  // Replaces the real connection pool from SlaughterhouseWebApplication.
  @MockitoBean private DatabaseConnection database;

  @Test
  void partOnATrayHasItsDataAndLinks() throws Exception
  {
    when(partService.findPartById(11)).thenReturn(Optional.of(part(11, 7)));

    mockMvc.perform(get(PARTS + "/11"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.partId").value(11))
        .andExpect(jsonPath("$.animalId").value(1))
        .andExpect(jsonPath("$.partType").value("PORK_HAM"))
        .andExpect(jsonPath("$.weight").value(12.5))
        .andExpect(jsonPath("$.registrationTime").value("2026-10-20T09:30:00"))
        .andExpect(jsonPath("$.trayId").value(7))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts/11")))
        .andExpect(jsonPath("$._links.animal.href", endsWith("/api/animals/1")))
        .andExpect(jsonPath("$._links.animalParts.href", endsWith("/api/parts?animalId=1")))
        .andExpect(jsonPath("$._links.tray.href", endsWith("/api/trays/7")));
  }

  @Test
  void partWithoutTrayHasNoTrayLink() throws Exception
  {
    when(partService.findPartById(11)).thenReturn(Optional.of(part(11, null)));

    mockMvc.perform(get(PARTS + "/11"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").isEmpty())
        .andExpect(jsonPath("$._links.tray").doesNotExist());
  }

  @Test
  void unknownPartIsNotFound() throws Exception
  {
    when(partService.findPartById(anyInt())).thenReturn(Optional.empty());

    mockMvc.perform(get(PARTS + "/999")).andExpect(status().isNotFound());
  }

  @Test
  void partsAreFoundByAnimalAndByTray() throws Exception
  {
    when(partService.findByAnimalId(1)).thenReturn(List.of(part(11, 7), part(12, null)));
    when(partService.findByTrayId(7)).thenReturn(List.of(part(11, 7)));

    mockMvc.perform(get(PARTS).param("animalId", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.parts", hasSize(2)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts?animalId=1")));
    mockMvc.perform(get(PARTS).param("trayId", "7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.parts", hasSize(1)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts?trayId=7")));
  }

  @Test
  void registeredPartIsReturnedWithItsLocation() throws Exception
  {
    when(partService.registerPart(1, PartType.PORK_HAM, 12.5f, 7)).thenReturn(part(11, 7));

    mockMvc.perform(post(PARTS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"animalId\": 1, \"partType\": \"PORK_HAM\", \"weight\": 12.5, \"trayId\": 7}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith("/api/parts/11")))
        .andExpect(jsonPath("$.partId").value(11));
  }

  @Test
  void partCanBeRegisteredWithoutTray() throws Exception
  {
    when(partService.registerPart(1, PartType.PORK_HAM, 12.5f, null)).thenReturn(part(11, null));

    mockMvc.perform(post(PARTS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"animalId\": 1, \"partType\": \"PORK_HAM\", \"weight\": 12.5}"))
        .andExpect(status().isCreated());

    verify(partService).registerPart(1, PartType.PORK_HAM, 12.5f, null);
  }

  @Test
  void partWithMissingOrInvalidValuesIsBadRequest() throws Exception
  {
    String[] bodies = {
        "{\"partType\": \"PORK_HAM\", \"weight\": 12.5}",
        "{\"animalId\": 1, \"weight\": 12.5}",
        "{\"animalId\": 1, \"partType\": \"PORK_HAM\"}",
        "{\"animalId\": 1, \"partType\": \"PORK_HAM\", \"weight\": 0}",
        "{\"animalId\": 1, \"partType\": \"UNICORN_WING\", \"weight\": 12.5}"};

    for (String body : bodies)
    {
      mockMvc.perform(post(PARTS).contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest());
    }
    verify(partService, never()).registerPart(anyInt(), any(), anyFloat(), any());
  }

  @Test
  void brokenBusinessRuleIsConflict() throws Exception
  {
    when(partService.registerPart(1, PartType.BEEF_RIB, 12.5f, null))
        .thenThrow(new BusinessRuleException("BEEF_RIB does not come from a PIG"));

    mockMvc.perform(post(PARTS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"animalId\": 1, \"partType\": \"BEEF_RIB\", \"weight\": 12.5}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("BEEF_RIB does not come from a PIG"));
  }

  @Test
  void unknownAnimalIsNotFound() throws Exception
  {
    when(partService.registerPart(999, PartType.PORK_HAM, 12.5f, null))
        .thenThrow(new NoSuchElementException("No animal with id 999"));

    mockMvc.perform(post(PARTS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"animalId\": 999, \"partType\": \"PORK_HAM\", \"weight\": 12.5}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void partIsPutInTray() throws Exception
  {
    when(partService.putPartInTray(11, 7)).thenReturn(part(11, 7));

    mockMvc.perform(put(PARTS + "/11/tray").contentType(MediaType.APPLICATION_JSON)
            .content("{\"trayId\": 7}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(7))
        .andExpect(jsonPath("$._links.tray.href", endsWith("/api/trays/7")));
  }

  @Test
  void movingWithoutTrayIdIsBadRequest() throws Exception
  {
    mockMvc.perform(put(PARTS + "/11/tray").contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest());

    verify(partService, never()).putPartInTray(anyInt(), anyInt());
  }

  @Test
  void partIsTakenOffItsTray() throws Exception
  {
    when(partService.removePartFromTray(11)).thenReturn(part(11, null));

    mockMvc.perform(delete(PARTS + "/11/tray"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").isEmpty());
  }

  @Test
  void movingPartInRecalledProductIsConflict() throws Exception
  {
    // What the database's recall lock raises (SQLState 23001).
    when(partService.removePartFromTray(11)).thenThrow(new RepositoryException(
        "Could not take part 11 off its tray",
        new SQLException("Part 11 is in a recalled product", "23001")));

    mockMvc.perform(delete(PARTS + "/11/tray"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value(
            "Could not take part 11 off its tray: it is part of a recalled product"));
  }

  @Test
  void partIsDeleted() throws Exception
  {
    when(partService.findPartById(11)).thenReturn(Optional.of(part(11, null)));

    mockMvc.perform(delete(PARTS + "/11")).andExpect(status().isNoContent());

    verify(partService).deletePart(11);
  }

  @Test
  void deletingUnknownPartIsNotFound() throws Exception
  {
    when(partService.findPartById(anyInt())).thenReturn(Optional.empty());

    mockMvc.perform(delete(PARTS + "/999")).andExpect(status().isNotFound());

    verify(partService, never()).deletePart(anyInt());
  }

  private static Part part(int partId, Integer trayId)
  {
    DateTime registered = DateTime.newBuilder()
        .setYear(2026).setMonth(10).setDay(20).setHours(9).setMinutes(30)
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
    Part part = new Part(partId, 1, 12.5f, PartType.PORK_HAM, registered);
    part.setTrayId(trayId);
    return part;
  }
}
