package main.slaughterhouse.server.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests every /api/parts endpoint and the station 2 rules through the whole
 * web API against the real database. The fixture is described in
 * {@link StationTwoApiTestBase}.
 */
@EnabledIf("main.slaughterhouse.dao.DatabaseConnection#isConfigured")
class PartApiTest extends StationTwoApiTestBase
{
  // ----------------------------------------------------------------- Register

  @Test
  void registeredPartCanBeFetchedFromItsLocation() throws Exception
  {
    ResultActions created = postPart(PIG, "PORK_BELLY", 8.25f, null)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.animalId").value(PIG))
        .andExpect(jsonPath("$.partType").value("PORK_BELLY"))
        .andExpect(jsonPath("$.weight").value(8.25))
        .andExpect(jsonPath("$.registrationTime", notNullValue()))
        .andExpect(jsonPath("$.trayId").isEmpty());
    int partId = idFrom(created, "partId");

    getUrl(created.andReturn().getResponse().getHeader("Location"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.partId").value(partId))
        .andExpect(jsonPath("$._links.animal.href", endsWith("/api/animals/" + PIG)))
        .andExpect(jsonPath("$._links.tray").doesNotExist());
  }

  @Test
  void partIsRegisteredStraightOntoATray() throws Exception
  {
    int partId = idFrom(postPart(PIG, "PORK_HAM", 11f, EMPTY_HAM_TRAY)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.trayId").value(EMPTY_HAM_TRAY))
        .andExpect(jsonPath("$._links.tray.href", endsWith("/api/trays/" + EMPTY_HAM_TRAY))),
        "partId");

    getUrl(TRAYS + "/" + EMPTY_HAM_TRAY)
        .andExpect(jsonPath("$.currentWeight").value(11.0))
        .andExpect(jsonPath("$.partIds", contains(partId)));
  }

  @Test
  void partOfUnknownAnimalIsNotFound() throws Exception
  {
    expectProblem(postPart(UNKNOWN_ID, "PORK_HAM", 5f, null), 404, "No animal");
  }

  @Test
  void unregisteredAnimalCannotBeCut() throws Exception
  {
    expectProblem(postPart(UNREGISTERED, "PORK_HAM", 5f, null), 409, "not registered");
  }

  @Test
  void partTypeMustComeFromTheAnimalsSpecies() throws Exception
  {
    expectProblem(postPart(PIG, "BEEF_RIB", 5f, null), 409, "does not come from a PIG");
  }

  @Test
  void partsCannotWeighMoreThanTheAnimal() throws Exception
  {
    // The pig weighs 110 kg and already has 27.5 kg of parts.
    expectProblem(postPart(PIG, "PORK_HAM", 85f, null), 409, "more than the animal");

    getUrl(PARTS + "?animalId=" + PIG).andExpect(jsonPath("$._embedded.parts", hasSize(3)));
  }

  @Test
  void partOnFullTrayIsNotSaved() throws Exception
  {
    // HAM_TRAY holds 12.5 of 20 kg.
    expectProblem(postPart(PIG, "PORK_HAM", 10f, HAM_TRAY), 409, "does not fit on tray");

    getUrl(PARTS + "?animalId=" + PIG).andExpect(jsonPath("$._embedded.parts", hasSize(3)));
  }

  @Test
  void partOnTrayForAnotherTypeIsNotSaved() throws Exception
  {
    expectProblem(postPart(PIG, "PORK_HAM", 5f, LOIN_TRAY), 409, "is for PORK_LOIN");

    getUrl(PARTS + "?animalId=" + PIG).andExpect(jsonPath("$._embedded.parts", hasSize(3)));
  }

  @Test
  void partOnUnknownTrayIsNotFoundAndNotSaved() throws Exception
  {
    expectProblem(postPart(PIG, "PORK_HAM", 5f, UNKNOWN_ID), 404, "No tray");

    getUrl(PARTS + "?animalId=" + PIG).andExpect(jsonPath("$._embedded.parts", hasSize(3)));
  }

  @Test
  void invalidPartIsBadRequest() throws Exception
  {
    postJson(PARTS, "{\"partType\": \"PORK_HAM\", \"weight\": 5}")
        .andExpect(status().isBadRequest());
    postJson(PARTS, "{\"animalId\": " + PIG + ", \"partType\": \"PORK_HAM\", \"weight\": -1}")
        .andExpect(status().isBadRequest());
    postJson(PARTS, "{\"animalId\": " + PIG + ", \"partType\": \"UNICORN_WING\", \"weight\": 5}")
        .andExpect(status().isBadRequest());

    getUrl(PARTS + "?animalId=" + PIG).andExpect(jsonPath("$._embedded.parts", hasSize(3)));
  }

  // --------------------------------------------------------------------- Read

  @Test
  void partOnATrayHasItsDataAndLinks() throws Exception
  {
    getUrl(PARTS + "/" + PART_ON_TRAY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.partId").value(PART_ON_TRAY))
        .andExpect(jsonPath("$.animalId").value(PIG))
        .andExpect(jsonPath("$.partType").value("PORK_HAM"))
        .andExpect(jsonPath("$.weight").value(12.5))
        .andExpect(jsonPath("$.trayId").value(HAM_TRAY))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts/" + PART_ON_TRAY)))
        .andExpect(jsonPath("$._links.animal.href", endsWith("/api/animals/" + PIG)))
        .andExpect(jsonPath("$._links.animalParts.href", endsWith("/api/parts?animalId=" + PIG)))
        .andExpect(jsonPath("$._links.tray.href", endsWith("/api/trays/" + HAM_TRAY)));
  }

  @Test
  void unknownPartIsNotFound() throws Exception
  {
    getUrl(PARTS + "/" + UNKNOWN_ID).andExpect(status().isNotFound());
  }

  @Test
  void partsAreFoundByAnimalAndByTray() throws Exception
  {
    getUrl(PARTS + "?animalId=" + PIG)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.parts[*].partId",
            containsInAnyOrder(PART_ON_TRAY, PART_LOOSE, PART_RECALLED)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts?animalId=" + PIG)));
    getUrl(PARTS + "?trayId=" + HAM_TRAY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.parts[*].partId", contains(PART_ON_TRAY)));
  }

  @Test
  void animalWithoutPartsHasAnEmptyList() throws Exception
  {
    getUrl(PARTS + "?animalId=" + COW)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded").doesNotExist())
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/parts?animalId=" + COW)));
  }

  // --------------------------------------------------------------- Move: tray

  @Test
  void loosePartIsPutInTray() throws Exception
  {
    putInTray(PART_LOOSE, EMPTY_HAM_TRAY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(EMPTY_HAM_TRAY));

    getUrl(TRAYS + "/" + EMPTY_HAM_TRAY)
        .andExpect(jsonPath("$.currentWeight").value(10.0))
        .andExpect(jsonPath("$.partIds", contains(PART_LOOSE)));
  }

  @Test
  void partIsMovedFromOneTrayToAnother() throws Exception
  {
    putInTray(PART_ON_TRAY, EMPTY_HAM_TRAY)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").value(EMPTY_HAM_TRAY));

    getUrl(TRAYS + "/" + HAM_TRAY).andExpect(jsonPath("$.partIds", hasSize(0)));
    getUrl(TRAYS + "/" + EMPTY_HAM_TRAY).andExpect(jsonPath("$.partIds", contains(PART_ON_TRAY)));
  }

  @Test
  void partThatDoesNotFitStaysWhereItWas() throws Exception
  {
    // HAM_TRAY holds 12.5 of 20 kg, and PART_LOOSE weighs 10 kg.
    expectProblem(putInTray(PART_LOOSE, HAM_TRAY), 409, "does not fit on tray");

    getUrl(PARTS + "/" + PART_LOOSE).andExpect(jsonPath("$.trayId").isEmpty());
  }

  @Test
  void partCannotGoOnTrayForAnotherType() throws Exception
  {
    expectProblem(putInTray(PART_LOOSE, LOIN_TRAY), 409, "is for PORK_LOIN");
  }

  @Test
  void movingToUnknownTrayOrUnknownPartIsNotFound() throws Exception
  {
    expectProblem(putInTray(PART_LOOSE, UNKNOWN_ID), 404, "No tray");
    expectProblem(putInTray(UNKNOWN_ID, EMPTY_HAM_TRAY), 404, "No part");
  }

  @Test
  void moveWithoutTrayIdIsBadRequest() throws Exception
  {
    mockMvc.perform(put(PARTS + "/" + PART_LOOSE + "/tray")
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void partIsTakenOffItsTray() throws Exception
  {
    mockMvc.perform(delete(PARTS + "/" + PART_ON_TRAY + "/tray"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").isEmpty())
        .andExpect(jsonPath("$._links.tray").doesNotExist());

    getUrl(TRAYS + "/" + HAM_TRAY)
        .andExpect(jsonPath("$.currentWeight").value(0.0))
        .andExpect(jsonPath("$.partIds", hasSize(0)));
  }

  @Test
  void takingLoosePartOffATrayChangesNothing() throws Exception
  {
    mockMvc.perform(delete(PARTS + "/" + PART_LOOSE + "/tray"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.trayId").isEmpty());
  }

  // ------------------------------------------------------------------ Recall

  @Test
  void partInRecalledProductCannotBeMoved() throws Exception
  {
    expectProblem(mockMvc.perform(delete(PARTS + "/" + PART_RECALLED + "/tray")), 409,
        "recalled product");
    expectProblem(putInTray(PART_RECALLED, EMPTY_HAM_TRAY), 409, "recalled product");

    getUrl(PARTS + "/" + PART_RECALLED).andExpect(jsonPath("$.trayId").value(RECALLED_TRAY));
  }

  // ------------------------------------------------------------------- Delete

  @Test
  void loosePartIsDeleted() throws Exception
  {
    mockMvc.perform(delete(PARTS + "/" + PART_LOOSE)).andExpect(status().isNoContent());

    getUrl(PARTS + "/" + PART_LOOSE).andExpect(status().isNotFound());
  }

  @Test
  void partOnATrayCannotBeDeleted() throws Exception
  {
    expectProblem(mockMvc.perform(delete(PARTS + "/" + PART_ON_TRAY)), 409, "take it off first");

    getUrl(PARTS + "/" + PART_ON_TRAY).andExpect(status().isOk());
  }

  @Test
  void deletingUnknownPartIsNotFound() throws Exception
  {
    mockMvc.perform(delete(PARTS + "/" + UNKNOWN_ID)).andExpect(status().isNotFound());
  }

  // --------------------------------------------------------------- Helpers

  private ResultActions postPart(int animalId, String partType, float weight, Integer trayId)
      throws Exception
  {
    return postJson(PARTS, "{\"animalId\": " + animalId + ", \"partType\": \"" + partType
        + "\", \"weight\": " + weight + (trayId == null ? "" : ", \"trayId\": " + trayId) + "}");
  }

  private ResultActions putInTray(int partId, int trayId) throws Exception
  {
    return mockMvc.perform(put(PARTS + "/" + partId + "/tray")
        .contentType(MediaType.APPLICATION_JSON).content("{\"trayId\": " + trayId + "}"));
  }
}
