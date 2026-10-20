package main.slaughterhouse.server.controller;

import com.jayway.jsonpath.JsonPath;
import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.dao.DatabaseConnection;
import main.slaughterhouse.dao.PartDAOImpl;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests every /api/animals endpoint through the whole web API: controller,
 * service, repository and DAO against the real database. MockMvc calls the
 * controller directly, so no server is started and HTTPS is not involved.
 * <p>
 * Needs db.properties (like DAOTest) - the tests are skipped otherwise.
 * <p>
 * Each test gets its own animals with ids from {@link #BASE_ID} upwards,
 * arrival times in January 2020 and origin Iceland, so the time-range queries
 * see only them. They are deleted before and after each test, together with
 * any animal a test creates through POST.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIf("main.slaughterhouse.dao.DatabaseConnection#isConfigured")
class AnimalApiTest
{
  private static final String ANIMALS = "/api/animals";
  private static final int BASE_ID = 980_000;

  // Registered cow, the only animal in the 980-990 kg range.
  private static final int COW = BASE_ID + 1;
  // Registered pig with a part, so it cannot be deleted.
  private static final int PIG = BASE_ID + 2;
  // Arrived, not registered yet.
  private static final int UNREGISTERED = BASE_ID + 3;
  private static final int PART_OF_PIG = BASE_ID + 101;
  private static final int UNKNOWN_ID = 999_999_999;

  @Autowired private MockMvc mockMvc;
  @Autowired private AnimalDAO animalDAO;
  @Autowired private DatabaseConnection database;

  // Ids of animals created through POST, deleted in tearDown().
  private final List<Integer> createdIds = new ArrayList<>();

  @BeforeEach
  void createFixture() throws SQLException
  {
    deleteTestRows();

    animalDAO.create(animal(COW, AnimalType.COW, 985.5f,
        time(2020, 1, 10, 8), time(2020, 1, 10, 9)));
    animalDAO.create(animal(PIG, AnimalType.PIG, 110f,
        time(2020, 1, 12, 8), time(2020, 1, 12, 8, 30)));
    animalDAO.create(animal(UNREGISTERED, null, 0f, time(2020, 1, 20, 8), null));
    new PartDAOImpl(database).create(new Part(PART_OF_PIG, PIG, 12.5f, PartType.PORK_HAM, null));
  }

  @AfterEach
  void tearDown() throws SQLException
  {
    deleteTestRows();
  }

  // ------------------------------------------------------------ GET list / by id

  @Test
  void pageOfAnimalsHasTheRequestedSizeAndASelfLink() throws Exception
  {
    mockMvc.perform(get(ANIMALS).param("page", "0").param("size", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals", hasSize(2)))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/animals?page=0&size=2")));
  }

  @Test
  void negativePageIsBadRequest() throws Exception
  {
    expectProblem(mockMvc.perform(get(ANIMALS).param("page", "-1")), 400, "page");
  }

  @Test
  void animalHasItsDataAndLinks() throws Exception
  {
    mockMvc.perform(get(ANIMALS + "/" + COW))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.animalId").value(COW))
        .andExpect(jsonPath("$.species").value("COW"))
        .andExpect(jsonPath("$.weight").value(985.5))
        .andExpect(jsonPath("$.origin").value("Iceland"))
        .andExpect(jsonPath("$.arrivalTime").value("2020-01-10T08:00:00"))
        .andExpect(jsonPath("$.registrationTime").value("2020-01-10T09:00:00"))
        .andExpect(jsonPath("$._links.self.href", endsWith("/api/animals/" + COW)))
        .andExpect(jsonPath("$._links.animals.href", endsWith("/api/animals?page=0&size=20")));
  }

  @Test
  void unregisteredAnimalHasNoSpeciesWeightOrRegistrationTime() throws Exception
  {
    mockMvc.perform(get(ANIMALS + "/" + UNREGISTERED))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.species", nullValue()))
        .andExpect(jsonPath("$.weight", nullValue()))
        .andExpect(jsonPath("$.registrationTime", nullValue()));
  }

  @Test
  void unknownAnimalIsNotFound() throws Exception
  {
    mockMvc.perform(get(ANIMALS + "/" + UNKNOWN_ID))
        .andExpect(status().isNotFound());
  }

  // ------------------------------------------------------------------ Finders

  @Test
  void bySpeciesIgnoresCaseAndReturnsOnlyThatSpecies() throws Exception
  {
    mockMvc.perform(get(ANIMALS).param("species", "cow"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId", hasItem(COW)))
        .andExpect(jsonPath("$._embedded.animals[*].species", everyItem(is("COW"))));
  }

  @Test
  void unknownSpeciesIsBadRequest() throws Exception
  {
    expectProblem(mockMvc.perform(get(ANIMALS).param("species", "dog")), 400,
        "Unknown species: dog");
  }

  @Test
  void byOriginAcceptsNameInAnyCaseAndCountryCode() throws Exception
  {
    for (String origin : List.of("Iceland", "iceland", "IS"))
    {
      mockMvc.perform(get(ANIMALS).param("origin", origin))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$._embedded.animals[*].animalId",
              hasItemsOf(COW, PIG, UNREGISTERED)))
          .andExpect(jsonPath("$._embedded.animals[*].origin", everyItem(is("Iceland"))));
    }
  }

  @Test
  void unknownOriginGivesNoAnimals() throws Exception
  {
    mockMvc.perform(get(ANIMALS).param("origin", "Atlantis"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded").doesNotExist());
  }

  @Test
  void byWeightRange() throws Exception
  {
    mockMvc.perform(get(ANIMALS).param("minWeight", "980").param("maxWeight", "990"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId", hasItem(COW)))
        .andExpect(jsonPath("$._embedded.animals[*].animalId", not(hasItem(PIG))));
  }

  @Test
  void reversedWeightRangeIsBadRequest() throws Exception
  {
    expectProblem(mockMvc.perform(get(ANIMALS).param("minWeight", "100").param("maxWeight", "50")),
        400, "lowerWeight cannot be more than higherWeight");
  }

  @Test
  void byArrivalTimeRange() throws Exception
  {
    mockMvc.perform(get(ANIMALS)
            .param("arrivedFrom", "2020-01-01T00:00:00")
            .param("arrivedTo", "2020-01-15T00:00:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId", containsInAnyOrder(COW, PIG)));
  }

  @Test
  void reversedTimeRangeIsBadRequest() throws Exception
  {
    expectProblem(mockMvc.perform(get(ANIMALS)
            .param("arrivedFrom", "2020-02-01T00:00:00")
            .param("arrivedTo", "2020-01-01T00:00:00")),
        400, "The start of the time range cannot be after the end");
  }

  @Test
  void invalidDateIsBadRequest() throws Exception
  {
    mockMvc.perform(get(ANIMALS)
            .param("arrivedFrom", "not-a-date")
            .param("arrivedTo", "2020-01-01T00:00:00"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void byRegistrationTimeRangeLeavesOutUnregisteredAnimals() throws Exception
  {
    mockMvc.perform(get(ANIMALS)
            .param("registeredFrom", "2020-01-01T00:00:00")
            .param("registeredTo", "2020-01-31T00:00:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId", containsInAnyOrder(COW, PIG)));
  }

  @Test
  void byOriginAndArrivalTimeRange() throws Exception
  {
    mockMvc.perform(get(ANIMALS)
            .param("origin", "Iceland")
            .param("arrivedFrom", "2020-01-11T00:00:00")
            .param("arrivedTo", "2020-01-31T00:00:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId",
            containsInAnyOrder(PIG, UNREGISTERED)));
  }

  @Test
  void bySpeciesAndArrivalTimeRange() throws Exception
  {
    mockMvc.perform(get(ANIMALS)
            .param("species", "PIG")
            .param("arrivedFrom", "2020-01-01T00:00:00")
            .param("arrivedTo", "2020-01-31T00:00:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$._embedded.animals[*].animalId", containsInAnyOrder(PIG)));
  }

  // ------------------------------------------------------------------- POST

  @Test
  void arrivedAnimalIsCreatedWithAGeneratedId() throws Exception
  {
    MvcResult result = mockMvc.perform(post(ANIMALS).contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"arrivalTime": "2020-01-25T08:00:00", "origin": "Denmark"}"""))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.animalId", greaterThanOrEqualTo(1_000_000)))
        .andExpect(jsonPath("$.species", nullValue()))
        .andExpect(jsonPath("$.weight", nullValue()))
        .andExpect(jsonPath("$.registrationTime", nullValue()))
        .andExpect(jsonPath("$.origin").value("Denmark"))
        .andReturn();
    int id = rememberCreated(result);

    mockMvc.perform(get(ANIMALS + "/" + id))
        .andExpect(status().isOk());
    // The Location header points to the new animal.
    assertTrue(result.getResponse().getHeader("Location").endsWith("/api/animals/" + id));
  }

  @Test
  void animalWithSpeciesIsRegisteredWhenCreated() throws Exception
  {
    MvcResult result = mockMvc.perform(post(ANIMALS).contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"arrivalTime": "2020-01-25T08:00:00", "species": "COW",
                 "weight": 612, "origin": "ie"}"""))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", containsString("/api/animals/")))
        .andExpect(jsonPath("$.species").value("COW"))
        .andExpect(jsonPath("$.weight").value(612.0))
        .andExpect(jsonPath("$.registrationTime", notNullValue()))
        // The country code is saved as the country, and returned by name.
        .andExpect(jsonPath("$.origin").value("Ireland"))
        .andReturn();
    rememberCreated(result);
  }

  @Test
  void createWithoutArrivalTimeIsBadRequest() throws Exception
  {
    postAnimal("""
        {"species": "PIG", "weight": 100}""")
        .andExpect(status().isBadRequest());
  }

  @Test
  void createWithArrivalInTheFutureIsBadRequest() throws Exception
  {
    expectProblem(postAnimal("""
        {"arrivalTime": "2099-01-01T00:00:00"}"""), 400, "arrivalTime cannot be in the future");
  }

  @Test
  void createWithSpeciesButNoWeightIsBadRequest() throws Exception
  {
    expectProblem(postAnimal("""
        {"arrivalTime": "2020-01-25T08:00:00", "species": "PIG"}"""),
        400, "weight must be more than 0");
  }

  @Test
  void createWithUnknownSpeciesIsBadRequest() throws Exception
  {
    postAnimal("""
        {"arrivalTime": "2020-01-25T08:00:00", "species": "DOG", "weight": 5}""")
        .andExpect(status().isBadRequest());
  }

  @Test
  void createWithNegativeWeightIsBadRequest() throws Exception
  {
    postAnimal("""
        {"arrivalTime": "2020-01-25T08:00:00", "species": "PIG", "weight": -3}""")
        .andExpect(status().isBadRequest());
  }

  @Test
  void createWithUnknownCountryIsBadRequest() throws Exception
  {
    expectProblem(postAnimal("""
        {"arrivalTime": "2020-01-25T08:00:00", "origin": "Atlantis"}"""),
        400, "Unknown country: Atlantis");
  }

  // -------------------------------------------------------------------- PUT

  @Test
  void updateRegistersAnArrivedAnimal() throws Exception
  {
    putAnimal(UNREGISTERED, """
        {"arrivalTime": "2020-01-20T08:00:00", "species": "LAMB", "weight": 45, "origin": "is"}""")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.animalId").value(UNREGISTERED))
        .andExpect(jsonPath("$.species").value("LAMB"))
        .andExpect(jsonPath("$.weight").value(45.0))
        .andExpect(jsonPath("$.registrationTime", notNullValue()))
        .andExpect(jsonPath("$.origin").value("Iceland"));

    // The change is saved, not only returned.
    mockMvc.perform(get(ANIMALS + "/" + UNREGISTERED))
        .andExpect(jsonPath("$.species").value("LAMB"));
  }

  @Test
  void updateOfUnknownAnimalIsNotFound() throws Exception
  {
    putAnimal(UNKNOWN_ID, """
        {"arrivalTime": "2020-01-20T08:00:00", "origin": "Denmark"}""")
        .andExpect(status().isNotFound());
  }

  @Test
  void arrivalAfterRegistrationIsBadRequest() throws Exception
  {
    // The cow was registered 2020-01-10 09:00.
    expectProblem(putAnimal(COW, """
        {"arrivalTime": "2020-01-10T10:00:00", "species": "COW", "weight": 985.5}"""),
        400, "registrationTime cannot be before arrivalTime");
  }

  @Test
  void updateWithoutArrivalTimeIsBadRequest() throws Exception
  {
    putAnimal(COW, """
        {"species": "COW", "weight": 985.5}""")
        .andExpect(status().isBadRequest());
  }

  // ----------------------------------------------------------------- DELETE

  @Test
  void deletedAnimalIsGone() throws Exception
  {
    mockMvc.perform(delete(ANIMALS + "/" + COW))
        .andExpect(status().isNoContent());

    mockMvc.perform(get(ANIMALS + "/" + COW))
        .andExpect(status().isNotFound());
  }

  @Test
  void deleteOfUnknownAnimalIsNotFound() throws Exception
  {
    mockMvc.perform(delete(ANIMALS + "/" + UNKNOWN_ID))
        .andExpect(status().isNotFound());
  }

  @Test
  void animalWithPartsCannotBeDeleted() throws Exception
  {
    expectProblem(mockMvc.perform(delete(ANIMALS + "/" + PIG)), 409,
        "other data still refers to it");

    mockMvc.perform(get(ANIMALS + "/" + PIG))
        .andExpect(status().isOk());
  }

  // ---------------------------------------------------------------- Helpers

  private ResultActions postAnimal(String json) throws Exception
  {
    ResultActions result = mockMvc.perform(post(ANIMALS)
        .contentType(MediaType.APPLICATION_JSON).content(json));
    // Clean up if a test that expects an error creates an animal after all.
    if (result.andReturn().getResponse().getStatus() == 201)
    {
      rememberCreated(result.andReturn());
    }
    return result;
  }

  private ResultActions putAnimal(int id, String json) throws Exception
  {
    return mockMvc.perform(put(ANIMALS + "/" + id)
        .contentType(MediaType.APPLICATION_JSON).content(json));
  }

  /**
   * Checks the status and that the ProblemDetail body explains the error.
   */
  private static void expectProblem(ResultActions result, int status, String detailPart)
      throws Exception
  {
    result.andExpect(status().is(status))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.detail", containsString(detailPart)));
  }

  private int rememberCreated(MvcResult result) throws Exception
  {
    int id = JsonPath.read(result.getResponse().getContentAsString(), "$.animalId");
    createdIds.add(id);
    return id;
  }

  // hasItems(...) with a typed result, so jsonPath() accepts it.
  private static Matcher<Iterable<Integer>> hasItemsOf(Integer... ids)
  {
    return hasItems(ids);
  }

  private static Animal animal(int id, AnimalType species, float weight,
      LocalDateTime arrival, LocalDateTime registration)
  {
    Animal animal = new Animal();
    animal.setAnimalId(id);
    animal.setArrivalTime(TimeMapper.toDateTime(arrival));
    animal.setRegistrationTime(TimeMapper.toDateTime(registration));
    animal.setSpecies(species);
    animal.setWeight(weight);
    animal.setOrigin("Iceland");
    return animal;
  }

  private static LocalDateTime time(int year, int month, int day, int hour)
  {
    return time(year, month, day, hour, 0);
  }

  private static LocalDateTime time(int year, int month, int day, int hour, int minute)
  {
    return LocalDateTime.of(year, month, day, hour, minute);
  }

  private void deleteTestRows() throws SQLException
  {
    String created = createdIds.isEmpty() ? "-1"
        : createdIds.stream().map(String::valueOf).collect(Collectors.joining(","));
    String range = " BETWEEN " + BASE_ID + " AND " + (BASE_ID + 999);

    try (Connection connection = database.getConnection();
        Statement statement = connection.createStatement())
    {
      statement.executeUpdate("DELETE FROM part WHERE part_id" + range
          + " OR animal_id" + range + " OR animal_id IN (" + created + ")");
      statement.executeUpdate("DELETE FROM animal WHERE animal_id" + range
          + " OR animal_id IN (" + created + ")");
    }
    createdIds.clear();
  }
}
