package main.slaughterhouse.server.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests every /api/trays endpoint through the whole web API against the real
 * database. The fixture is described in {@link StationTwoApiTestBase}.
 */
@EnabledIf("main.slaughterhouse.dao.DatabaseConnection#isConfigured")
class TrayApiTest extends StationTwoApiTestBase
{
  // ------------------------------------------------------------------- Create

  @Test
  void createdTrayIsEmptyAndCanBeFetchedFromItsLocation() throws Exception
  {
    ResultActions created = postJson(TRAYS, "{\"maxWeight\": 25.5, \"partType\": \"LAMB_LEG\"}")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.partType").value("LAMB_LEG"))
        .andExpect(jsonPath("$.maxWeight").value(25.5))
        .andExpect(jsonPath("$.currentWeight").value(0.0))
        .andExpect(jsonPath("$.partIds", hasSize(0)));
    String location = created.andReturn().getResponse().getHeader("Location");
    int trayId = idFrom(created, "trayId");

    getUrl(location)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(trayId))
        .andExpect(jsonPath("$.partType").value("LAMB_LEG"));
  }

  @Test
  void createdTrayGetsGeneratedId() throws Exception
  {
    postJson(TRAYS, "{\"maxWeight\": 40, \"partType\": \"PORK_HAM\"}")
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", matchesPattern(".*/api/trays/\\d+")))
        .andExpect(jsonPath("$.trayId", greaterThanOrEqualTo(1_000_000)));
  }

  @Test
  void invalidTrayIsBadRequest() throws Exception
  {
    postJson(TRAYS, "{\"maxWeight\": 40}").andExpect(status().isBadRequest());
    postJson(TRAYS, "{\"maxWeight\": 0, \"partType\": \"PORK_HAM\"}")
        .andExpect(status().isBadRequest());
    postJson(TRAYS, "{\"maxWeight\": 40, \"partType\": \"UNICORN_WING\"}")
        .andExpect(status().isBadRequest());
  }

  // --------------------------------------------------------------------- Read

  @Test
  void trayShowsItsPartsWeightAndLinks() throws Exception
  {
    getUrl(TRAYS + "/" + HAM_TRAY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(HAM_TRAY))
        .andExpect(jsonPath("$.partType").value("PORK_HAM"))
        .andExpect(jsonPath("$.maxWeight").value(20.0))
        .andExpect(jsonPath("$.currentWeight").value(12.5))
        .andExpect(jsonPath("$.partIds", contains(PART_ON_TRAY)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays/" + HAM_TRAY)))
        .andExpect(jsonPath("$._links.parts.href", endsWith("/api/parts?trayId=" + HAM_TRAY)))
        .andExpect(jsonPath("$._links.trays.href", endsWith("/api/trays")));
  }

  @Test
  void partsLinkLeadsToThePartsOnTheTray() throws Exception
  {
    String partsLink = JsonPath.read(
        getUrl(TRAYS + "/" + HAM_TRAY).andReturn().getResponse().getContentAsString(),
        "$._links.parts.href");

    getUrl(partsLink)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.parts", hasSize(1)))
        .andExpect(jsonPath("$._embedded.parts[0].partId").value(PART_ON_TRAY));
  }

  @Test
  void unknownTrayIsNotFound() throws Exception
  {
    getUrl(TRAYS + "/" + UNKNOWN_ID).andExpect(status().isNotFound());
  }

  @Test
  void allTraysIncludeTheFixtureTrays() throws Exception
  {
    getUrl(TRAYS)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.trays[*].trayId", hasItem(HAM_TRAY)))
        .andExpect(jsonPath("$._embedded.trays[*].trayId", hasItem(LOIN_TRAY)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays")));
  }

  @Test
  void traysAreFoundByPartType() throws Exception
  {
    getUrl(TRAYS + "?partType=PORK_LOIN")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.trays[*].partType", everyItem(is("PORK_LOIN"))))
        .andExpect(jsonPath("$._embedded.trays[*].trayId", hasItem(LOIN_TRAY)))
        .andExpect(jsonPath("$._embedded.trays[*].trayId", not(hasItem(HAM_TRAY))))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/trays?partType=PORK_LOIN")));
  }

  @Test
  void unknownPartTypeIsBadRequest() throws Exception
  {
    getUrl(TRAYS + "?partType=UNICORN_WING").andExpect(status().isBadRequest());
  }

  // ------------------------------------------------------------------- Delete

  @Test
  void emptyTrayIsDeleted() throws Exception
  {
    mockMvc.perform(delete(TRAYS + "/" + LOIN_TRAY)).andExpect(status().isNoContent());

    getUrl(TRAYS + "/" + LOIN_TRAY).andExpect(status().isNotFound());
  }

  @Test
  void trayWithPartsCannotBeDeleted() throws Exception
  {
    expectProblem(mockMvc.perform(delete(TRAYS + "/" + HAM_TRAY)), 409, "still has 1 parts");

    getUrl(TRAYS + "/" + HAM_TRAY).andExpect(status().isOk());
  }

  @Test
  void trayPackedIntoAProductCannotBeDeleted() throws Exception
  {
    // PACKED_TRAY is empty, so only the product's foreign key stops the delete.
    expectProblem(mockMvc.perform(delete(TRAYS + "/" + PACKED_TRAY)), 409,
        "other data still refers to it");

    getUrl(TRAYS + "/" + PACKED_TRAY).andExpect(status().isOk());
  }

  @Test
  void deletingUnknownTrayIsNotFound() throws Exception
  {
    mockMvc.perform(delete(TRAYS + "/" + UNKNOWN_ID)).andExpect(status().isNotFound());
  }
}
