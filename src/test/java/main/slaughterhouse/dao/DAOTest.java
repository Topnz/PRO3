package main.slaughterhouse.dao;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integration tests for the DAOs against a real database.
 * <p>
 * and database/schema.sql to have been run. The tests are skipped otherwise.
 * <p>
 * All test rows use ids from {@link #BASE_ID} upwards and are deleted
 * before and after each test, so existing data is left alone.
 */
class DAOTest
{
  private static final int BASE_ID = 990_000;

  private static final int ANIMAL_1 = BASE_ID + 1;
  private static final int ANIMAL_2 = BASE_ID + 2;
  private static final int PART_1 = BASE_ID + 11;
  private static final int PART_2 = BASE_ID + 12;
  private static final int PART_3 = BASE_ID + 13;
  private static final int TRAY_1 = BASE_ID + 21;
  private static final int TRAY_2 = BASE_ID + 22;
  private static final int PRODUCT_1 = BASE_ID + 31;
  private static final int PRODUCT_2 = BASE_ID + 32;

  private static DatabaseConnection database;

  private AnimalDAO animalDAO;
  private PartDAO partDAO;
  private TrayDAO trayDAO;
  private ProductDAO productDAO;

  @BeforeAll
  static void connect()
  {
    assumeTrue(DatabaseConnection.isConfigured(),
        "No database settings in db.properties - skipping database tests");
    database = DatabaseConnection.fromConfig();
  }

  @BeforeEach
  void setUp() throws SQLException
  {
    PartDAOImpl partDAOImpl = new PartDAOImpl(database);
    animalDAO = new AnimalDAOImpl(database);
    partDAO = partDAOImpl;
    trayDAO = new TrayDAOImpl(database, partDAOImpl);
    productDAO = new ProductDAOImpl(database);

    deleteTestRows();
  }

  @AfterEach
  void tearDown() throws SQLException
  {
    deleteTestRows();
  }

  // ---------------------------------------------------------------- Animal

  @Test
  void animalIsSavedAndFetched() throws SQLException
  {
    Animal animal = createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f);
    animalDAO.create(animal);

    Optional<Animal> fetched = animalDAO.getById(ANIMAL_1);

    assertTrue(fetched.isPresent());
    assertEquals(animal, fetched.get());
  }

  @Test
  void animalIsUpdated() throws SQLException
  {
    Animal animal = createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f);
    animalDAO.create(animal);

    animal.setWeight(99.25f);
    animal.setSpecies(AnimalType.COW);
    animal.setOrigin("Uruguay");
    animal.setRegistrationTime(dateTime(2026, 9, 28, 14, 0));
    animalDAO.update(animal);

    assertEquals(animal, animalDAO.getById(ANIMAL_1).orElseThrow());
  }

  @Test
  void animalIsDeleted() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));

    animalDAO.delete(ANIMAL_1);

    assertTrue(animalDAO.getById(ANIMAL_1).isEmpty());
  }

  @Test
  void missingAnimalReturnsEmpty() throws SQLException
  {
    assertTrue(animalDAO.getById(ANIMAL_1).isEmpty());
  }

  @Test
  void getAllAnimalsContainsSavedAnimals() throws SQLException
  {
    Animal animal1 = createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f);
    Animal animal2 = createAnimal(ANIMAL_2, AnimalType.LAMB, 40f);
    animalDAO.create(animal1);
    animalDAO.create(animal2);

    List<Animal> all = animalDAO.getAll();

    assertTrue(all.contains(animal1));
    assertTrue(all.contains(animal2));
  }

  @Test
  void animalWithoutRegistrationIsSavedAndFetched() throws SQLException
  {
    // Freshly arrived animals have only an arrival time.
    Animal animal = new Animal();
    animal.setArrivalTime(dateTime(2026, 9, 28, 8, 0));
    animal.setAnimalId(ANIMAL_1);
    animalDAO.create(animal);

    Animal fetched = animalDAO.getById(ANIMAL_1).orElseThrow();

    assertEquals(animal.getArrivalTime(), fetched.getArrivalTime());
    assertNull(fetched.getRegistrationTime());
    assertNull(fetched.getSpecies());
    assertNull(fetched.getOrigin());
  }

  // ------------------------------------------------------------------ Part

  @Test
  void partIsSavedAndFetched() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    Part part = new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM,
        dateTime(2026, 9, 28, 11, 0));
    partDAO.create(part);

    Part fetched = partDAO.getById(PART_1).orElseThrow();

    assertPartEquals(part, fetched);
  }

  @Test
  void partWeightIsUpdated() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    Part part = new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM,
        dateTime(2026, 9, 28, 11, 0));
    partDAO.create(part);

    part.setPartWeight(11.75f);
    partDAO.update(part);

    assertEquals(11.75f, partDAO.getById(PART_1).orElseThrow().getPartWeight());
  }

  @Test
  void partsAreFetchedByAnimal() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    animalDAO.create(createAnimal(ANIMAL_2, AnimalType.PIG, 98f));
    partDAO.create(new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_2, ANIMAL_1, 8f, PartType.PORK_LOIN, null));
    partDAO.create(new Part(PART_3, ANIMAL_2, 13f, PartType.PORK_HAM, null));

    List<Integer> partIds = ids(partDAO.getPartsByAnimalId(ANIMAL_1), Part::getPartId);

    assertEquals(List.of(PART_1, PART_2), partIds);
  }

  @Test
  void partWithUnknownAnimalIsRejected()
  {
    Part part = new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null);

    assertThrows(SQLException.class, () -> partDAO.create(part));
  }

  // ------------------------------------------------------------------ Tray

  @Test
  void trayIsSavedAndFetchedWithParts() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    animalDAO.create(createAnimal(ANIMAL_2, AnimalType.PIG, 98f));
    Part part1 = new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null);
    Part part2 = new Part(PART_2, ANIMAL_2, 13f, PartType.PORK_HAM, null);
    partDAO.create(part1);
    partDAO.create(part2);

    Tray tray = new Tray(TRAY_1, 50f, PartType.PORK_HAM);
    tray.addPart(part1);
    tray.addPart(part2);
    trayDAO.create(tray);

    Tray fetched = trayDAO.getById(TRAY_1).orElseThrow();

    assertEquals(50f, fetched.getMaxWeight());
    assertEquals(PartType.PORK_HAM, fetched.getPartType());
    assertEquals(2, fetched.getAmountOfParts());
    assertEquals(25.5f, fetched.getCurrentWeight());
    assertEquals(List.of(PART_1, PART_2), ids(fetched.getParts(), Part::getPartId));
  }

  @Test
  void partIsAddedToAndRemovedFromTray() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    partDAO.create(new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null));
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));

    trayDAO.addPartToTray(TRAY_1, PART_1);
    assertEquals(1, trayDAO.getById(TRAY_1).orElseThrow().getAmountOfParts());
    assertEquals(List.of(PART_1), ids(partDAO.getPartsByTrayId(TRAY_1), Part::getPartId));

    trayDAO.removePartFromTray(TRAY_1, PART_1);
    assertEquals(0, trayDAO.getById(TRAY_1).orElseThrow().getAmountOfParts());
  }

  @Test
  void partKnowsItsTray() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    Part onTray = new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null);
    onTray.setTrayId(TRAY_1);
    partDAO.create(onTray);
    partDAO.create(new Part(PART_2, ANIMAL_1, 13f, PartType.PORK_HAM, null));

    assertEquals(TRAY_1, partDAO.getById(PART_1).orElseThrow().getTrayId());
    assertNull(partDAO.getById(PART_2).orElseThrow().getTrayId());
  }

  @Test
  void partOnlyGoesOnTrayIfItFits() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    trayDAO.create(new Tray(TRAY_1, 20f, PartType.PORK_HAM));
    partDAO.create(new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_2, ANIMAL_1, 13f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_3, ANIMAL_1, 7.5f, PartType.PORK_HAM, null));

    assertTrue(trayDAO.addPartToTrayIfItFits(TRAY_1, PART_1));
    assertFalse(trayDAO.addPartToTrayIfItFits(TRAY_1, PART_2)); // 25.5 > 20
    assertTrue(trayDAO.addPartToTrayIfItFits(TRAY_1, PART_3));  // exactly 20
    // A part already on the tray is not counted twice.
    assertTrue(trayDAO.addPartToTrayIfItFits(TRAY_1, PART_1));

    assertEquals(List.of(PART_1, PART_3),
        ids(partDAO.getPartsByTrayId(TRAY_1), Part::getPartId));
    assertNull(partDAO.getById(PART_2).orElseThrow().getTrayId());
  }

  @Test
  void traysAreFetchedByPartTypeAndIds() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    trayDAO.create(new Tray(TRAY_2, 30f, PartType.PORK_LOIN));

    List<Integer> hamTrays = ids(trayDAO.getTraysByPartType(PartType.PORK_HAM), Tray::getTrayId);
    List<Integer> byIds = ids(trayDAO.getAllWithIds(List.of(TRAY_1, TRAY_2)), Tray::getTrayId);

    assertTrue(hamTrays.contains(TRAY_1));
    assertFalse(hamTrays.contains(TRAY_2));
    assertEquals(List.of(TRAY_1, TRAY_2), byIds);
  }

  @Test
  void trayIsUpdated() throws SQLException
  {
    Tray tray = new Tray(TRAY_1, 50f, PartType.PORK_HAM);
    trayDAO.create(tray);

    tray.setMaxWeight(75f);
    trayDAO.update(tray);

    assertEquals(75f, trayDAO.getById(TRAY_1).orElseThrow().getMaxWeight());
  }

  // --------------------------------------------------------------- Product

  @Test
  void halfAnimalProductIsSavedAndFetched() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    trayDAO.create(new Tray(TRAY_2, 30f, PartType.PORK_LOIN));

    HalfAnimalProduct product = new HalfAnimalProduct(PRODUCT_1, AnimalType.PIG);
    product.setPackedTime(dateTime(2026, 9, 28, 15, 30));
    product.setDestination("Netto Aarhus");
    product.setTrayId(TRAY_1);
    product.setTrayId(TRAY_2);
    productDAO.create(product);

    Product fetched = productDAO.getById(PRODUCT_1).orElseThrow();

    assertInstanceOf(HalfAnimalProduct.class, fetched);
    assertEquals(AnimalType.PIG, ((HalfAnimalProduct) fetched).getAnimalType());
    assertProductEquals(product, fetched);
  }

  @Test
  void repackProductIsSavedAndFetched() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));

    RepackProduct product = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 4);
    product.setPackedTime(dateTime(2026, 9, 28, 15, 30));
    product.setDestination("Rema 1000 Horsens");
    product.setTrayId(TRAY_1);
    productDAO.create(product);

    Product fetched = productDAO.getById(PRODUCT_1).orElseThrow();

    assertInstanceOf(RepackProduct.class, fetched);
    assertEquals(PartType.PORK_HAM, ((RepackProduct) fetched).getPartType());
    assertEquals(4, ((RepackProduct) fetched).getQuantity());
    assertProductEquals(product, fetched);
  }

  @Test
  void productUpdateReplacesTrays() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    trayDAO.create(new Tray(TRAY_2, 50f, PartType.PORK_HAM));

    RepackProduct product = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 4);
    product.setTrayId(TRAY_1);
    productDAO.create(product);

    RepackProduct changed = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 6);
    changed.setDestination("Føtex Vejle");
    changed.setTrayId(TRAY_2);
    productDAO.update(changed);

    Product fetched = productDAO.getById(PRODUCT_1).orElseThrow();
    assertProductEquals(changed, fetched);
    assertEquals(6, ((RepackProduct) fetched).getQuantity());
  }

  @Test
  void productIsDeleted() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    RepackProduct product = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 4);
    product.setTrayId(TRAY_1);
    productDAO.create(product);

    productDAO.delete(PRODUCT_1);

    assertTrue(productDAO.getById(PRODUCT_1).isEmpty());
  }

  @Test
  void productWithUnknownTrayIsNotSaved() throws SQLException
  {
    RepackProduct product = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 4);
    product.setTrayId(TRAY_1);

    assertThrows(SQLException.class, () -> productDAO.create(product));
    // The transaction must roll back the product row too.
    assertTrue(productDAO.getById(PRODUCT_1).isEmpty());
  }

  // ---------------------------------------------------------------- Recall

  @Test
  void recallFindsAnimalsInProductAndProductsFromAnimal() throws SQLException
  {
    createRecallChain();

    assertEquals(List.of(ANIMAL_1, ANIMAL_2),
        ids(animalDAO.getAnimalsByProductId(PRODUCT_1), Animal::getAnimalId));
    assertEquals(List.of(ANIMAL_2),
        ids(animalDAO.getAnimalsByProductId(PRODUCT_2), Animal::getAnimalId));

    assertEquals(List.of(PRODUCT_1),
        ids(productDAO.getProductsByAnimalId(ANIMAL_1), Product::getProductId));
    assertEquals(List.of(PRODUCT_1, PRODUCT_2),
        ids(productDAO.getProductsByAnimalId(ANIMAL_2), Product::getProductId));
  }

  @Test
  void productIsRecalledAndKept() throws SQLException
  {
    createRecallChain();
    DateTime recalledAt = dateTime(2026, 10, 1, 12, 0);

    assertTrue(productDAO.recall(PRODUCT_2, recalledAt, "Salmonella"));

    Product fetched = productDAO.getById(PRODUCT_2).orElseThrow();
    assertTrue(fetched.isRecalled());
    assertEquals(recalledAt, fetched.getRecalledAt());
    assertEquals("Salmonella", fetched.getRecallReason());
    assertFalse(productDAO.getById(PRODUCT_1).orElseThrow().isRecalled());
    assertTrue(ids(productDAO.getRecalled(), Product::getProductId).contains(PRODUCT_2));
  }

  @Test
  void secondRecallKeepsTheFirst() throws SQLException
  {
    createRecallChain();
    DateTime first = dateTime(2026, 10, 1, 12, 0);
    productDAO.recall(PRODUCT_2, first, "Salmonella");

    assertFalse(productDAO.recall(PRODUCT_2, dateTime(2026, 10, 2, 12, 0), "Again"));

    Product fetched = productDAO.getById(PRODUCT_2).orElseThrow();
    assertEquals(first, fetched.getRecalledAt());
    assertEquals("Salmonella", fetched.getRecallReason());
  }

  @Test
  void recallByAnimalRecallsOnlyItsProducts() throws SQLException
  {
    createRecallChain();
    DateTime recalledAt = dateTime(2026, 10, 1, 12, 0);

    List<Product> recalled = productDAO.recallProductsByAnimalId(ANIMAL_1, recalledAt, null);

    assertEquals(List.of(PRODUCT_1), ids(recalled, Product::getProductId));
    assertTrue(recalled.get(0).isRecalled());
    assertNull(recalled.get(0).getRecallReason());
    assertTrue(productDAO.getById(PRODUCT_1).orElseThrow().isRecalled());
    assertFalse(productDAO.getById(PRODUCT_2).orElseThrow().isRecalled());
  }

  @Test
  void recalledProductCannotBeDeletedOrChanged() throws SQLException
  {
    createRecallChain();
    productDAO.recall(PRODUCT_2, dateTime(2026, 10, 1, 12, 0), "Salmonella");

    assertRecallLocked(() -> productDAO.delete(PRODUCT_2));

    Product changed = productDAO.getById(PRODUCT_2).orElseThrow();
    changed.setDestination("Somewhere else");
    assertRecallLocked(() -> productDAO.update(changed));

    assertEquals("Netto Aarhus", productDAO.getById(PRODUCT_2).orElseThrow().getDestination());
  }

  @Test
  void partInRecalledProductCannotBeDeletedOrMoved() throws SQLException
  {
    createRecallChain();
    productDAO.recall(PRODUCT_2, dateTime(2026, 10, 1, 12, 0), "Salmonella");

    // Part 2 lies in tray 2, which is packed into the recalled product 2.
    assertRecallLocked(() -> partDAO.delete(PART_2));
    assertRecallLocked(() -> trayDAO.removePartFromTray(TRAY_2, PART_2));

    // Part 1 is only in product 1, which is not recalled.
    trayDAO.removePartFromTray(TRAY_1, PART_1);
  }

  @Test
  void recallBeforePackingIsRejected() throws SQLException
  {
    createRecallChain(); // packed 2026-09-28 15:30

    assertThrows(SQLException.class,
        () -> productDAO.recall(PRODUCT_1, dateTime(2026, 9, 28, 15, 0), null));
  }

  /**
   * Animal 1 -> part 1 -> tray 1 -> product 1
   * Animal 2 -> part 2 -> tray 2 -> product 1 and product 2
   */
  private void createRecallChain() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    animalDAO.create(createAnimal(ANIMAL_2, AnimalType.PIG, 98f));
    partDAO.create(new Part(PART_1, ANIMAL_1, 12.5f, PartType.PORK_HAM, null));
    partDAO.create(new Part(PART_2, ANIMAL_2, 13f, PartType.PORK_HAM, null));

    Tray tray1 = new Tray(TRAY_1, 50f, PartType.PORK_HAM);
    tray1.addPart(partDAO.getById(PART_1).orElseThrow());
    trayDAO.create(tray1);
    Tray tray2 = new Tray(TRAY_2, 50f, PartType.PORK_HAM);
    tray2.addPart(partDAO.getById(PART_2).orElseThrow());
    trayDAO.create(tray2);

    RepackProduct product1 = new RepackProduct(PRODUCT_1, PartType.PORK_HAM, 2);
    product1.setTrayId(TRAY_1);
    product1.setTrayId(TRAY_2);
    product1.setPackedTime(dateTime(2026, 9, 28, 15, 30));
    productDAO.create(product1);
    RepackProduct product2 = new RepackProduct(PRODUCT_2, PartType.PORK_HAM, 1);
    product2.setTrayId(TRAY_2);
    product2.setPackedTime(dateTime(2026, 9, 28, 15, 30));
    product2.setDestination("Netto Aarhus");
    productDAO.create(product2);
  }

  private static void assertRecallLocked(org.junit.jupiter.api.function.Executable action)
  {
    SQLException e = assertThrows(SQLException.class, action);
    assertEquals("23001", e.getSQLState());
  }

  // ------------------------------------------------ Generated ids and CHECK

  @Test
  void animalWithIdZeroGetsGeneratedId() throws SQLException
  {
    Animal animal = createAnimal(0, AnimalType.PIG, 105.5f);
    int animalId = animalDAO.create(animal);
    try
    {
      // Generated ids start above the test and seed ranges.
      assertTrue(animalId >= 1_000_000);
      assertEquals(animalId, animal.getAnimalId());
      assertEquals(animal, animalDAO.getById(animalId).orElseThrow());
    }
    finally
    {
      animalDAO.delete(animalId);
    }
  }

  @Test
  void productWithIdZeroGetsGeneratedIdAndItsTrays() throws SQLException
  {
    trayDAO.create(new Tray(TRAY_1, 50f, PartType.PORK_HAM));
    RepackProduct product = new RepackProduct(0, PartType.PORK_HAM, 4);
    product.setTrayId(TRAY_1);

    int productId = productDAO.create(product);
    try
    {
      assertTrue(productId >= 1_000_000);
      assertEquals(List.of(TRAY_1), productDAO.getById(productId).orElseThrow().getTrayIds());
    }
    finally
    {
      productDAO.delete(productId);
    }
  }

  @Test
  void negativeAnimalWeightIsRejected()
  {
    Animal animal = createAnimal(ANIMAL_1, AnimalType.PIG, -5f);

    assertThrows(SQLException.class, () -> animalDAO.create(animal));
  }

  @Test
  void registrationBeforeArrivalIsRejected()
  {
    Animal animal = createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f);
    animal.setRegistrationTime(dateTime(2026, 9, 28, 7, 0)); // arrival is 08:00

    assertThrows(SQLException.class, () -> animalDAO.create(animal));
  }

  @Test
  void partWithoutWeightIsRejected() throws SQLException
  {
    animalDAO.create(createAnimal(ANIMAL_1, AnimalType.PIG, 105.5f));
    Part part = new Part(PART_1, ANIMAL_1, 0f, PartType.PORK_HAM, null);

    assertThrows(SQLException.class, () -> partDAO.create(part));
  }

  // --------------------------------------------------------------- Helpers

  private static Animal createAnimal(int animalId, AnimalType species, float weight)
  {
    Animal animal = new Animal();
    animal.setArrivalTime(dateTime(2026, 9, 28, 8, 0));
    animal.setAnimalId(animalId);
    animal.setSpecies(species);
    animal.setWeight(weight);
    animal.setOrigin("Denmark");
    animal.setRegistrationTime(dateTime(2026, 9, 28, 9, 15));
    return animal;
  }

  /**
   * Builds a UTC DateTime shaped exactly like the ones the DAOs return,
   * so objects can be compared with equals().
   */
  private static DateTime dateTime(int year, int month, int day, int hours, int minutes)
  {
    return DateTime.newBuilder()
        .setYear(year)
        .setMonth(month)
        .setDay(day)
        .setHours(hours)
        .setMinutes(minutes)
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }

  private static void assertPartEquals(Part expected, Part actual)
  {
    assertEquals(expected.getPartId(), actual.getPartId());
    assertEquals(expected.getAnimalId(), actual.getAnimalId());
    assertEquals(expected.getPartWeight(), actual.getPartWeight());
    assertEquals(expected.getPartType(), actual.getPartType());
    assertEquals(expected.getRegistrationTime(), actual.getRegistrationTime());
  }

  private static void assertProductEquals(Product expected, Product actual)
  {
    assertEquals(expected.getProductId(), actual.getProductId());
    assertEquals(expected.getProductCategory(), actual.getProductCategory());
    assertEquals(expected.getPackedTime(), actual.getPackedTime());
    assertEquals(expected.getDestination(), actual.getDestination());
    assertEquals(expected.getRecalledAt(), actual.getRecalledAt());
    assertEquals(expected.getRecallReason(), actual.getRecallReason());
    assertEquals(expected.getTrayIds().stream().sorted().collect(Collectors.toList()),
        actual.getTrayIds().stream().sorted().collect(Collectors.toList()));
  }

  private static <T> List<Integer> ids(java.util.Collection<T> items,
      java.util.function.ToIntFunction<T> id)
  {
    return items.stream().map(id::applyAsInt).sorted().collect(Collectors.toList());
  }



  // Recalled products are locked, so the clean-up switches the lock off (see schema.sql).
  private static void deleteTestRows() throws SQLException
  {
    try (Connection connection = database.getConnection();
        Statement statement = connection.createStatement())
    {
      connection.setAutoCommit(false);
      statement.execute("SET LOCAL slaughterhouse.maintenance = 'on'");
      String range = " BETWEEN " + BASE_ID + " AND " + (BASE_ID + 999);
      statement.executeUpdate("DELETE FROM product_tray WHERE product_id" + range
          + " OR tray_id" + range);
      statement.executeUpdate("DELETE FROM product WHERE product_id" + range);
      statement.executeUpdate("DELETE FROM part WHERE part_id" + range
          + " OR animal_id" + range);
      statement.executeUpdate("DELETE FROM tray WHERE tray_id" + range);
      statement.executeUpdate("DELETE FROM animal WHERE animal_id" + range);
      connection.commit();
    }
  }
}