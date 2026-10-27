package main.slaughterhouse.server.controller;

import com.jayway.jsonpath.JsonPath;
import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.dao.DatabaseConnection;
import main.slaughterhouse.dao.PartDAO;
import main.slaughterhouse.dao.ProductDAOImpl;
import main.slaughterhouse.dao.TrayDAO;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.RepackProduct;
import main.slaughterhouse.domain.Tray;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared fixture for the station 2 integration tests ({@link TrayApiTest},
 * {@link PartApiTest}): the whole web API - controller, service, repository,
 * DAO - against the real database. MockMvc calls the controllers directly, so
 * no server is started and HTTPS is not involved.
 * <p>
 * Needs db.properties (like DAOTest); the subclasses are skipped otherwise.
 * <p>
 * Every test starts from the same rows, with ids from {@link #BASE_ID} upwards:
 * <pre>
 *   PIG (110 kg) ── PART_ON_TRAY   12.5 kg PORK_HAM ── HAM_TRAY       (max 20)
 *               ├─ PART_LOOSE     10.0 kg PORK_HAM    (no tray)
 *               └─ PART_RECALLED   5.0 kg PORK_HAM ── RECALLED_TRAY  (max 40) ── RECALLED_PRODUCT
 *   COW (600 kg), UNREGISTERED (arrived only)
 *   EMPTY_HAM_TRAY (max 40), LOIN_TRAY (max 30) - both empty
 *   PACKED_TRAY (PORK_LOIN, empty) ── PACKED_PRODUCT (not recalled)
 * </pre>
 * The rows are deleted before and after each test, together with any part or
 * tray a test creates through POST. Recalled rows are locked by the database,
 * so the clean-up switches the lock off (see schema.sql).
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class StationTwoApiTestBase
{
  protected static final String TRAYS = "/api/trays";
  protected static final String PARTS = "/api/parts";
  protected static final int BASE_ID = 970_000;

  protected static final int PIG = BASE_ID + 1;
  protected static final int COW = BASE_ID + 2;
  protected static final int UNREGISTERED = BASE_ID + 3;

  protected static final int PART_ON_TRAY = BASE_ID + 11;
  protected static final int PART_LOOSE = BASE_ID + 12;
  protected static final int PART_RECALLED = BASE_ID + 13;

  protected static final int HAM_TRAY = BASE_ID + 21;
  protected static final int LOIN_TRAY = BASE_ID + 22;
  protected static final int RECALLED_TRAY = BASE_ID + 23;
  protected static final int PACKED_TRAY = BASE_ID + 24;
  protected static final int EMPTY_HAM_TRAY = BASE_ID + 25;

  protected static final int RECALLED_PRODUCT = BASE_ID + 31;
  protected static final int PACKED_PRODUCT = BASE_ID + 32;

  protected static final int UNKNOWN_ID = 999_999_999;

  @Autowired protected MockMvc mockMvc;
  @Autowired protected DatabaseConnection database;
  @Autowired private AnimalDAO animalDAO;
  @Autowired private PartDAO partDAO;
  @Autowired private TrayDAO trayDAO;

  // Ids of trays created through POST, deleted in tearDown(). Parts created
  // through POST belong to the fixture animals, so they are found by animal.
  private final List<Integer> createdTrayIds = new ArrayList<>();

  @BeforeEach
  void createFixture() throws SQLException
  {
    deleteTestRows();

    animalDAO.create(animal(PIG, AnimalType.PIG, 110f));
    animalDAO.create(animal(COW, AnimalType.COW, 600f));
    animalDAO.create(animal(UNREGISTERED, null, 0f));

    partDAO.create(new Part(PART_ON_TRAY, PIG, 12.5f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_LOOSE, PIG, 10f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_RECALLED, PIG, 5f, PartType.PORK_HAM, null));

    trayDAO.create(new Tray(HAM_TRAY, 20f, PartType.PORK_HAM));
    trayDAO.create(new Tray(LOIN_TRAY, 30f, PartType.PORK_LOIN));
    trayDAO.create(new Tray(RECALLED_TRAY, 40f, PartType.PORK_HAM));
    trayDAO.create(new Tray(PACKED_TRAY, 30f, PartType.PORK_LOIN));
    trayDAO.create(new Tray(EMPTY_HAM_TRAY, 40f, PartType.PORK_HAM));
    trayDAO.addPartToTray(HAM_TRAY, PART_ON_TRAY);
    trayDAO.addPartToTray(RECALLED_TRAY, PART_RECALLED);

    ProductDAOImpl productDAO = new ProductDAOImpl(database);
    productDAO.create(product(RECALLED_PRODUCT, PartType.PORK_HAM, RECALLED_TRAY));
    productDAO.create(product(PACKED_PRODUCT, PartType.PORK_LOIN, PACKED_TRAY));
    productDAO.recall(RECALLED_PRODUCT, TimeMapper.toDateTime(time(2020, 1, 20)),
        "Integration test");
  }

  @AfterEach
  void tearDown() throws SQLException
  {
    deleteTestRows();
  }

  // --------------------------------------------------------------- Helpers

  protected ResultActions postJson(String url, String json) throws Exception
  {
    ResultActions result = mockMvc.perform(post(url)
        .contentType(MediaType.APPLICATION_JSON).content(json));
    // Remember trays created through POST - also by tests expecting an error.
    if (url.equals(TRAYS) && result.andReturn().getResponse().getStatus() == 201)
    {
      createdTrayIds.add(JsonPath.read(result.andReturn().getResponse().getContentAsString(),
          "$.trayId"));
    }
    return result;
  }

  protected ResultActions getUrl(String url) throws Exception
  {
    return mockMvc.perform(get(url));
  }

  /**
   * Checks the status and that the ProblemDetail body explains the error.
   */
  protected static void expectProblem(ResultActions result, int status, String detailPart)
      throws Exception
  {
    result.andExpect(status().is(status))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.detail", containsString(detailPart)));
  }

  protected static int idFrom(ResultActions result, String idField) throws Exception
  {
    return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$." + idField);
  }

  private static Animal animal(int id, AnimalType species, float weight)
  {
    Animal animal = new Animal();
    animal.setAnimalId(id);
    animal.setArrivalTime(TimeMapper.toDateTime(time(2020, 1, 10)));
    if (species != null)
    {
      animal.setRegistrationTime(TimeMapper.toDateTime(time(2020, 1, 11)));
    }
    animal.setSpecies(species);
    animal.setWeight(weight);
    animal.setOrigin("Iceland");
    return animal;
  }

  private static RepackProduct product(int id, PartType partType, int trayId)
  {
    RepackProduct product = new RepackProduct(id, partType, 1);
    product.setPackedTime(TimeMapper.toDateTime(time(2020, 1, 15)));
    product.setDestination("Netto Aarhus");
    product.setTrayId(trayId);
    return product;
  }

  private static LocalDateTime time(int year, int month, int day)
  {
    return LocalDateTime.of(year, month, day, 8, 0);
  }

  private void deleteTestRows() throws SQLException
  {
    String range = " BETWEEN " + BASE_ID + " AND " + (BASE_ID + 999);
    String createdTrays = createdTrayIds.isEmpty() ? "-1"
        : createdTrayIds.stream().map(String::valueOf).collect(Collectors.joining(","));

    try (Connection connection = database.getConnection();
        Statement statement = connection.createStatement())
    {
      connection.setAutoCommit(false);
      statement.execute("SET LOCAL slaughterhouse.maintenance = 'on'");
      statement.executeUpdate("DELETE FROM product_tray WHERE product_id" + range
          + " OR tray_id" + range + " OR tray_id IN (" + createdTrays + ")");
      statement.executeUpdate("DELETE FROM product WHERE product_id" + range);
      statement.executeUpdate("DELETE FROM part WHERE part_id" + range
          + " OR animal_id" + range);
      statement.executeUpdate("DELETE FROM tray WHERE tray_id" + range
          + " OR tray_id IN (" + createdTrays + ")");
      statement.executeUpdate("DELETE FROM animal WHERE animal_id" + range);
      connection.commit();
    }
    createdTrayIds.clear();
  }
}
