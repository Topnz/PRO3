package main.slaughterhouse.domain;

/**
 * The type of a part that an animal is cut into at station 2.
 * <p>
 * Each part type belongs to exactly one {@link AnimalType}. This lets the
 * system group compatible parts (e.g. when packing "half an animal") and
 * trace parts back to their species during a product recall.
 */
public enum PartType {

  // ---- Cattle (beef) ----
  BEEF_CHUCK(AnimalType.COW),
  BEEF_RIB(AnimalType.COW),
  BEEF_SIRLOIN(AnimalType.COW),
  BEEF_TENDERLOIN(AnimalType.COW),
  BEEF_ROUND(AnimalType.COW),
  BEEF_BRISKET(AnimalType.COW),
  BEEF_SHANK(AnimalType.COW),
  BEEF_FLANK(AnimalType.COW),
  BEEF_PLATE(AnimalType.COW),
  BEEF_NECK(AnimalType.COW),
  BEEF_OXTAIL(AnimalType.COW),
  BEEF_TONGUE(AnimalType.COW),
  BEEF_CHEEK(AnimalType.COW),
  BEEF_LIVER(AnimalType.COW),
  BEEF_HEART(AnimalType.COW),
  BEEF_KIDNEY(AnimalType.COW),

  // ---- Pig (pork) ----
  PORK_SHOULDER(AnimalType.PIG),
  PORK_LOIN(AnimalType.PIG),
  PORK_TENDERLOIN(AnimalType.PIG),
  PORK_BELLY(AnimalType.PIG),
  PORK_HAM(AnimalType.PIG),
  PORK_HOCK(AnimalType.PIG),
  PORK_TROTTER(AnimalType.PIG),
  PORK_SPARE_RIBS(AnimalType.PIG),
  PORK_JOWL(AnimalType.PIG),
  PORK_NECK(AnimalType.PIG),
  PORK_LIVER(AnimalType.PIG),
  PORK_HEART(AnimalType.PIG),

  // ---- Chicken (poultry) ----
  CHICKEN_BREAST(AnimalType.CHICKEN),
  CHICKEN_THIGH(AnimalType.CHICKEN),
  CHICKEN_DRUMSTICK(AnimalType.CHICKEN),
  CHICKEN_WING(AnimalType.CHICKEN),
  CHICKEN_LEG(AnimalType.CHICKEN),          // whole leg (thigh + drumstick)
  CHICKEN_BACK(AnimalType.CHICKEN),
  CHICKEN_NECK(AnimalType.CHICKEN),
  CHICKEN_FEET(AnimalType.CHICKEN),
  CHICKEN_LIVER(AnimalType.CHICKEN),
  CHICKEN_HEART(AnimalType.CHICKEN),
  CHICKEN_GIZZARD(AnimalType.CHICKEN),

  // ---- Lamb / sheep ----
  LAMB_LEG(AnimalType.LAMB),
  LAMB_SHOULDER(AnimalType.LAMB),
  LAMB_LOIN(AnimalType.LAMB),
  LAMB_RACK(AnimalType.LAMB),
  LAMB_BREAST(AnimalType.LAMB),
  LAMB_SHANK(AnimalType.LAMB),
  LAMB_NECK(AnimalType.LAMB);

  private final AnimalType animalType;

  PartType(AnimalType animalType) {
    this.animalType = animalType;
  }

  /**
   * @return the animal species this part type comes from.
   */
  public AnimalType getAnimalType() {
    return animalType;
  }
}
