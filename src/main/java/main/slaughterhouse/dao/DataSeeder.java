package main.slaughterhouse.dao;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Fills the database with dummy data through the DAOs.
 * <p>
 * Run main() from the project folder (so db.properties is found).
 * All seeded rows use ids from {@link #SEED_BASE} upwards, and that range is
 * deleted before seeding, so the seeder can be run again and again without
 * touching other data.
 * <p>
 * The data forms a full chain: animal -> parts -> trays -> products, so recall
 * queries (animals in a product, products from an animal) return something.
 * A few products are recalled - every product from one sick animal, plus one
 * single product - so the recall history is not empty either.
 */
public class DataSeeder
{
  private static final int SEED_BASE = 100_000;
  private static final int SEED_END = SEED_BASE + 99_999;

  private static final int FIRST_ANIMAL_ID = SEED_BASE + 1;
  private static final int FIRST_PART_ID = SEED_BASE + 10_001;
  private static final int FIRST_TRAY_ID = SEED_BASE + 50_001;
  private static final int FIRST_PRODUCT_ID = SEED_BASE + 80_001;

  private static final int REGISTERED_ANIMALS = 40;
  private static final int UNREGISTERED_ANIMALS = 6;
  // The last few animals are cut but their parts are not on a tray yet.
  private static final int ANIMALS_WITHOUT_TRAYS = 4;

  private static final String[] DESTINATIONS = {
      "Netto Aarhus", "Netto Horsens", "Rema 1000 Horsens", "Rema 1000 Vejle",
      "Føtex Vejle", "Føtex Aalborg", "Bilka Tilst", "Bilka Odense", "Lidl Silkeborg",
      "Meny Skanderborg", "SuperBrugsen Randers", "Coop 365 Herning", "Salling Aarhus",
      "Kvickly Viborg", "Restaurant Frederikshøj", "Slagter Munch København"};

  // Must be names (or codes) in the country table.
  private static final String[] ORIGINS = {
      "Denmark", "Germany", "Sweden", "Poland", "Netherlands", "United Kingdom", "Ireland",
      "France", "Spain", "Uruguay", "Argentina", "Brazil", "New Zealand", "Australia"};

  private final Random random = new Random(42);

  private final AnimalDAO animalDAO;
  private final PartDAO partDAO;
  private final TrayDAO trayDAO;
  private final ProductDAO productDAO;
  private final DatabaseConnection database;

  private int nextAnimalId = FIRST_ANIMAL_ID;
  private int nextPartId = FIRST_PART_ID;
  private int nextTrayId = FIRST_TRAY_ID;
  private int nextProductId = FIRST_PRODUCT_ID;
  private LocalDateTime lastPacked;

  public DataSeeder(DatabaseConnection database)
  {
    PartDAOImpl partDAOImpl = new PartDAOImpl(database);
    this.database = database;
    this.animalDAO = new AnimalDAOImpl(database);
    this.partDAO = partDAOImpl;
    this.trayDAO = new TrayDAOImpl(database, partDAOImpl);
    this.productDAO = new ProductDAOImpl(database);
  }

  public static void main(String[] args) throws SQLException
  {
    if (!DatabaseConnection.isConfigured())
    {
      System.err.println("No database settings in db.properties - nothing seeded");
      return;
    }

    try (DatabaseConnection database = DatabaseConnection.fromConfig())
    {
      new DataSeeder(database).seed();
    }
  }

  public void seed() throws SQLException
  {
    System.out.println("Deleting old seed data (ids " + SEED_BASE + "-" + SEED_END + ")...");
    deleteSeedRows();

    LocalDateTime start = LocalDateTime.now().withSecond(0).withNano(0).minusDays(14);

    System.out.println("Creating animals...");
    List<Animal> animals = createAnimals(start);

    System.out.println("Cutting animals into parts...");
    List<Animal> registered = animals.subList(0, REGISTERED_ANIMALS);
    List<Part> partsForTrays = new ArrayList<>();
    for (int i = 0; i < registered.size(); i++)
    {
      List<Part> parts = createParts(registered.get(i));
      if (i < registered.size() - ANIMALS_WITHOUT_TRAYS)
      {
        partsForTrays.addAll(parts);
      }
      System.out.println("  animal " + (i + 1) + "/" + registered.size()
          + " -> " + parts.size() + " parts");
    }

    System.out.println("Putting parts on trays...");
    List<Tray> trays = createTrays(partsForTrays);

    System.out.println("Packing products...");
    int products = createProducts(trays, start.plusDays(1));

    System.out.println("Recalling products...");
    int recalled = recallProducts(registered);

    System.out.println("Done: " + animals.size() + " animals, "
        + (nextPartId - FIRST_PART_ID) + " parts, " + trays.size() + " trays, "
        + products + " products (" + recalled + " recalled).");
  }

  // --------------------------------------------------------------- Animals

  private List<Animal> createAnimals(LocalDateTime start) throws SQLException
  {
    List<Animal> animals = new ArrayList<>();
    LocalDateTime arrival = start;

    for (int i = 0; i < REGISTERED_ANIMALS; i++)
    {
      arrival = arrival.plusMinutes(60 + random.nextInt(360));
      AnimalType species = randomSpecies();

      Animal animal = new Animal();
      animal.setArrivalTime(dateTime(arrival));
      animal.setAnimalId(nextAnimalId++);
      animal.setSpecies(species);
      animal.setWeight(round(randomWeight(species)));
      animal.setOrigin(randomOrigin());
      animal.setRegistrationTime(dateTime(arrival.plusMinutes(15 + random.nextInt(90))));
      animalDAO.create(animal);
      animals.add(animal);
    }

    // Freshly arrived animals have only an arrival time and origin.
    LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
    for (int i = 0; i < UNREGISTERED_ANIMALS; i++)
    {
      Animal animal = new Animal();
      animal.setArrivalTime(dateTime(now.minusMinutes(10 + random.nextInt(240))));
      animal.setAnimalId(nextAnimalId++);
      animal.setOrigin(randomOrigin());
      animalDAO.create(animal);
      animals.add(animal);
    }

    return animals;
  }

  private AnimalType randomSpecies()
  {
    int roll = random.nextInt(100);
    if (roll < 45)
      return AnimalType.PIG;
    if (roll < 70)
      return AnimalType.COW;
    if (roll < 85)
      return AnimalType.LAMB;
    return AnimalType.CHICKEN;
  }

  private float randomWeight(AnimalType species)
  {
    switch (species)
    {
      case COW:
        return between(450, 750);
      case PIG:
        return between(90, 130);
      case LAMB:
        return between(35, 55);
      case CHICKEN:
        return between(1.8f, 3.2f);
      default:
        throw new IllegalArgumentException("Unknown animal type: " + species);
    }
  }

  // ----------------------------------------------------------------- Parts

  /**
   * Cuts the animal into two of every part needed for a half-animal product
   * (one per side) plus a few random extra parts of the same species.
   */
  private List<Part> createParts(Animal animal) throws SQLException
  {
    AnimalType species = animal.getSpecies();
    List<PartType> partTypes = new ArrayList<>();
    for (PartType required : new HalfAnimalProduct(0, species).getRequiredPartTypes())
    {
      partTypes.add(required);
      partTypes.add(required);
    }

    List<PartType> speciesTypes = partTypesOf(species);
    int extras = 1 + random.nextInt(3);
    for (int i = 0; i < extras; i++)
    {
      partTypes.add(speciesTypes.get(random.nextInt(speciesTypes.size())));
    }

    LocalDateTime cutTime = toLocal(animal.getRegistrationTime())
        .plusMinutes(30 + random.nextInt(120));

    List<Part> parts = new ArrayList<>();
    for (PartType partType : partTypes)
    {
      float weight = round(animal.getWeight() * between(0.02f, 0.08f));
      Part part = new Part(nextPartId++, animal.getAnimalId(), weight, partType,
          dateTime(cutTime));
      partDAO.create(part);
      parts.add(part);
      cutTime = cutTime.plusMinutes(1 + random.nextInt(3));
    }

    return parts;
  }

  private static List<PartType> partTypesOf(AnimalType species)
  {
    List<PartType> result = new ArrayList<>();
    for (PartType partType : PartType.values())
    {
      if (partType.getAnimalType() == species)
      {
        result.add(partType);
      }
    }
    return result;
  }

  // ----------------------------------------------------------------- Trays

  /**
   * Fills trays per part type: a part goes on the open tray of its type if it
   * fits, otherwise a new tray is started.
   */
  private List<Tray> createTrays(List<Part> parts) throws SQLException
  {
    Map<PartType, Tray> openTrays = new EnumMap<>(PartType.class);
    List<Tray> trays = new ArrayList<>();

    for (Part part : parts)
    {
      Tray tray = openTrays.get(part.getPartType());
      if (tray == null || tray.getCurrentWeight() + part.getPartWeight() > tray.getMaxWeight())
      {
        float maxWeight = Math.max(trayMaxWeight(part.getPartType().getAnimalType()),
            part.getPartWeight());
        tray = new Tray(nextTrayId++, maxWeight, part.getPartType());
        openTrays.put(part.getPartType(), tray);
        trays.add(tray);
      }
      tray.addPart(part);
    }

    for (Tray tray : trays)
    {
      trayDAO.create(tray);
    }

    // A few empty trays waiting for parts.
    PartType[] emptyTypes = {PartType.PORK_HAM, PartType.BEEF_RIB, PartType.LAMB_LEG,
        PartType.CHICKEN_WING};
    for (PartType partType : emptyTypes)
    {
      Tray tray = new Tray(nextTrayId++, trayMaxWeight(partType.getAnimalType()), partType);
      trayDAO.create(tray);
      trays.add(tray);
    }

    return trays;
  }

  private static float trayMaxWeight(AnimalType species)
  {
    switch (species)
    {
      case COW:
        return 150f;
      case PIG:
        return 40f;
      case LAMB:
        return 20f;
      case CHICKEN:
        return 5f;
      default:
        throw new IllegalArgumentException("Unknown animal type: " + species);
    }
  }

  // -------------------------------------------------------------- Products

  /**
   * Packs half-animal products (one tray of every required part type) and
   * repack products (parts of one type from one or two trays).
   * Some trays are left without a product.
   *
   * @return the number of products created
   */
  private int createProducts(List<Tray> trays, LocalDateTime firstPacked) throws SQLException
  {
    int count = 0;
    LocalDateTime packed = firstPacked;

    Map<PartType, List<Tray>> traysByType = new EnumMap<>(PartType.class);
    for (Tray tray : trays)
    {
      if (tray.getAmountOfParts() > 0)
      {
        traysByType.computeIfAbsent(tray.getPartType(), type -> new ArrayList<>()).add(tray);
      }
    }

    for (AnimalType species : AnimalType.values())
    {
      for (int i = 0; i < 3; i++)
      {
        HalfAnimalProduct product = new HalfAnimalProduct(nextProductId, species);
        List<Tray> chosen = new ArrayList<>();
        for (PartType required : product.getRequiredPartTypes())
        {
          List<Tray> candidates = traysByType.get(required);
          if (candidates == null || candidates.isEmpty())
          {
            chosen = null;
            break;
          }
          chosen.add(candidates.get(random.nextInt(candidates.size())));
        }
        if (chosen == null)
        {
          continue;
        }

        nextProductId++;
        for (Tray tray : chosen)
        {
          product.setTrayId(tray.getTrayId());
        }
        packed = packed.plusMinutes(20 + random.nextInt(180));
        product.setPackedTime(dateTime(packed));
        product.setDestination(randomDestination());
        productDAO.create(product);
        count++;
      }
    }

    for (List<Tray> sameType : traysByType.values())
    {
      for (Tray tray : sameType)
      {
        // Leave roughly a quarter of the trays unpacked.
        if (random.nextInt(4) == 0)
        {
          continue;
        }

        RepackProduct product = new RepackProduct(nextProductId++, tray.getPartType(),
            1 + random.nextInt(tray.getAmountOfParts()));
        product.setTrayId(tray.getTrayId());
        if (sameType.size() > 1 && random.nextInt(3) == 0)
        {
          Tray other = sameType.get(random.nextInt(sameType.size()));
          if (other.getTrayId() != tray.getTrayId())
          {
            product.setTrayId(other.getTrayId());
          }
        }
        packed = packed.plusMinutes(5 + random.nextInt(60));
        product.setPackedTime(dateTime(packed));
        product.setDestination(randomDestination());
        productDAO.create(product);
        count++;
      }
    }

    lastPacked = packed;
    return count;
  }

  // --------------------------------------------------------------- Recalls

  /**
   * Recalls every product from the first animal that went into a product
   * (as if it was found sick), and one more product on its own. Recall times
   * come after all packing.
   *
   * @return the number of recalled products
   */
  private int recallProducts(List<Animal> registered) throws SQLException
  {
    LocalDateTime recallTime = lastPacked.plusHours(6);
    int count = 0;

    for (Animal animal : registered)
    {
      if (!productDAO.getProductsByAnimalId(animal.getAnimalId()).isEmpty())
      {
        List<Product> recalled = productDAO.recallProductsByAnimalId(animal.getAnimalId(),
            dateTime(recallTime), "Salmonella found in animal #" + animal.getAnimalId());
        count += recalled.size();
        System.out.println("  animal " + animal.getAnimalId() + " -> "
            + recalled.size() + " products recalled");
        break;
      }
    }

    // One product recalled on its own: the newest product not recalled yet.
    List<Product> all = productDAO.getAll();
    for (int i = all.size() - 1; i >= 0; i--)
    {
      Product product = all.get(i);
      if (!product.isRecalled() && product.getProductId() >= FIRST_PRODUCT_ID)
      {
        productDAO.recall(product.getProductId(), dateTime(recallTime.plusDays(1)),
            "Packaging damaged in transport to " + product.getDestination());
        count++;
        System.out.println("  product " + product.getProductId() + " recalled");
        break;
      }
    }

    return count;
  }

  private String randomOrigin()
  {
    return ORIGINS[random.nextInt(ORIGINS.length)];
  }

  private String randomDestination()
  {
    return DESTINATIONS[random.nextInt(DESTINATIONS.length)];
  }

  // --------------------------------------------------------------- Helpers

  private float between(float min, float max)
  {
    return min + random.nextFloat() * (max - min);
  }

  private static float round(float value)
  {
    return Math.round(value * 100) / 100f;
  }

  private static DateTime dateTime(LocalDateTime time)
  {
    return DateTime.newBuilder()
        .setYear(time.getYear())
        .setMonth(time.getMonthValue())
        .setDay(time.getDayOfMonth())
        .setHours(time.getHour())
        .setMinutes(time.getMinute())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }

  private static LocalDateTime toLocal(DateTime time)
  {
    return LocalDateTime.of(time.getYear(), time.getMonth(), time.getDay(),
        time.getHours(), time.getMinutes());
  }

  /**
   * Recalled products are locked by the database, so the delete runs in one
   * transaction with the recall lock switched off (see schema.sql).
   */
  private void deleteSeedRows() throws SQLException
  {
    try (Connection connection = database.getConnection();
        Statement statement = connection.createStatement())
    {
      connection.setAutoCommit(false);
      statement.execute("SET LOCAL slaughterhouse.maintenance = 'on'");
      String range = " BETWEEN " + SEED_BASE + " AND " + SEED_END;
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
