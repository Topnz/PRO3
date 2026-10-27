package main.slaughterhouse.server.controller;

import main.slaughterhouse.dao.DatabaseConnection;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.assembler.PartModelAssembler;
import main.slaughterhouse.server.assembler.TrayModelAssembler;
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

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the /api/trays endpoints on their own: JSON in and out, links, status
 * codes and validation. The service is a mock, so no database is needed.
 */
@WebMvcTest(controllers = {TrayController.class, PartController.class})
@Import({TrayModelAssembler.class, PartModelAssembler.class})
class TrayControllerTest
{
  private static final String TRAYS = "/api/trays";

  @Autowired private MockMvc mockMvc;
  @MockitoBean private TrayServiceInterface trayService;
  @MockitoBean private PartServiceInterface partService;
  // Replaces the real connection pool from SlaughterhouseWebApplication.
  @MockitoBean private DatabaseConnection database;

  @Test
  void trayHasItsDataAndLinks() throws Exception
  {
    when(trayService.findTrayById(7)).thenReturn(Optional.of(trayWithTwoParts()));

    mockMvc.perform(get(TRAYS + "/7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(7))
        .andExpect(jsonPath("$.partType").value("PORK_HAM"))
        .andExpect(jsonPath("$.maxWeight").value(40.0))
        .andExpect(jsonPath("$.currentWeight").value(25.0))
        .andExpect(jsonPath("$.partIds", contains(11, 12)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays/7")))
        .andExpect(jsonPath("$._links.parts.href", endsWith("/api/parts?trayId=7")))
        .andExpect(jsonPath("$._links.trays.href", endsWith("/api/trays")));
  }

  @Test
  void unknownTrayIsNotFound() throws Exception
  {
    when(trayService.findTrayById(anyInt())).thenReturn(Optional.empty());

    mockMvc.perform(get(TRAYS + "/999")).andExpect(status().isNotFound());
  }

  @Test
  void allTraysAreListedWithASelfLink() throws Exception
  {
    when(trayService.findAll()).thenReturn(
        List.of(trayWithTwoParts(), new Tray(8, 5f, PartType.CHICKEN_WING)));

    mockMvc.perform(get(TRAYS))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.trays", hasSize(2)))
        .andExpect(jsonPath("$._embedded.trays[1].partIds", hasSize(0)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays")));
  }

  @Test
  void traysAreFoundByPartType() throws Exception
  {
    when(trayService.findByPartType(PartType.PORK_HAM)).thenReturn(List.of(trayWithTwoParts()));

    mockMvc.perform(get(TRAYS).param("partType", "PORK_HAM"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.trays[0].trayId").value(7))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays?partType=PORK_HAM")));
  }

  @Test
  void unknownPartTypeIsBadRequest() throws Exception
  {
    mockMvc.perform(get(TRAYS).param("partType", "UNICORN_WING"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createdTrayIsReturnedWithItsLocation() throws Exception
  {
    when(trayService.createTray(40f, PartType.PORK_HAM))
        .thenReturn(new Tray(7, 40f, PartType.PORK_HAM));

    mockMvc.perform(post(TRAYS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"maxWeight\": 40, \"partType\": \"PORK_HAM\"}"))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith("/api/trays/7")))
        .andExpect(jsonPath("$.trayId").value(7))
        .andExpect(jsonPath("$.currentWeight").value(0.0));
  }

  @Test
  void trayWithoutPartTypeOrPositiveMaxWeightIsBadRequest() throws Exception
  {
    mockMvc.perform(post(TRAYS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"maxWeight\": 40}"))
        .andExpect(status().isBadRequest());
    mockMvc.perform(post(TRAYS).contentType(MediaType.APPLICATION_JSON)
            .content("{\"maxWeight\": -1, \"partType\": \"PORK_HAM\"}"))
        .andExpect(status().isBadRequest());

    verify(trayService, never()).createTray(anyFloat(), any());
  }

  @Test
  void trayIsDeleted() throws Exception
  {
    when(trayService.findTrayById(8)).thenReturn(Optional.of(new Tray(8, 5f, PartType.CHICKEN_WING)));

    mockMvc.perform(delete(TRAYS + "/8")).andExpect(status().isNoContent());

    verify(trayService).deleteTray(8);
  }

  @Test
  void deletingUnknownTrayIsNotFound() throws Exception
  {
    when(trayService.findTrayById(anyInt())).thenReturn(Optional.empty());

    mockMvc.perform(delete(TRAYS + "/999")).andExpect(status().isNotFound());

    verify(trayService, never()).deleteTray(anyInt());
  }

  @Test
  void deletingTrayWithPartsIsConflict() throws Exception
  {
    when(trayService.findTrayById(7)).thenReturn(Optional.of(trayWithTwoParts()));
    doThrow(new BusinessRuleException("Tray 7 still has 2 parts")).when(trayService).deleteTray(7);

    mockMvc.perform(delete(TRAYS + "/7"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Tray 7 still has 2 parts"));
  }

  private static Tray trayWithTwoParts()
  {
    Tray tray = new Tray(7, 40f, PartType.PORK_HAM);
    tray.addPart(new Part(11, 1, 12.5f, PartType.PORK_HAM, null));
    tray.addPart(new Part(12, 2, 12.5f, PartType.PORK_HAM, null));
    return tray;
  }
}
