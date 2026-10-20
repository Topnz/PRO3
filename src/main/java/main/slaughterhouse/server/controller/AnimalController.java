package main.slaughterhouse.server.controller;


import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.server.service.AnimalServiceInterface;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/animals")

public class AnimalController
{
  private final AnimalServiceInterface animalService;

  public AnimalController(AnimalServiceInterface animalService)
  {
    this.animalService = animalService;
  }

  @GetMapping
  public List<Animal> getAllAnimals(
      @RequestParam int page,
      @RequestParam int size)
  {
    return animalService.findAll(page, size);
  }

  // ---------- Create ----------

  @PostMapping
  public ResponseEntity<Animal> createAnimal(@RequestBody Animal animal)
  {
    Animal created = animalService.createAnimal(animal);
    addLinks(created);
    return new ResponseEntity<>(created, HttpStatus.CREATED);
  }

  // ---------- Read ----------

  @GetMapping
  public ResponseEntity<List<Animal>> findAll(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size)
  {
    List<Animal> animals = animalService.findAll(page, size);
    animals.forEach(this::addSelfLink);
    return new ResponseEntity<>(animals, HttpStatus.OK);
  }

  @GetMapping("/{id}")
  public ResponseEntity<Animal> findAnimalById(@PathVariable("id") int id)
  {
    Optional<Animal> animal = animalService.findAnimalById(id);

    if (animal.isEmpty())
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);

    Animal a = animal.get();
    addLinks(a);
    return new ResponseEntity<>(a, HttpStatus.OK);
  }

  @GetMapping("/species/{species}")
  public ResponseEntity<List<Animal>> findBySpecies(@PathVariable("species") String species)
  {
    return ok(animalService.findBySpecies(species));
  }

  @GetMapping("/origin/{origin}")
  public ResponseEntity<List<Animal>> findByOrigin(@PathVariable("origin") String origin)
  {
    return ok(animalService.findByOrigin(origin));
  }

  @GetMapping("/weight")
  public ResponseEntity<List<Animal>> findByWeightRange(
      @RequestParam int lower,
      @RequestParam int higher)
  {
    return ok(animalService.findByWeightRange(lower, higher));
  }

  @GetMapping("/arrival")
  public ResponseEntity<List<Animal>> findByArrivalTimeRange(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to)
  {
    return ok(animalService.findByArrivalTimeRange(from, to));
  }

  @GetMapping("/registration")
  public ResponseEntity<List<Animal>> findByRegistrationTimeRange(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to)
  {
    return ok(animalService.findByRegistrationTimeRange(from, to));
  }

  @GetMapping("/origin/{origin}/time")
  public ResponseEntity<List<Animal>> findByOriginAndTimeRange(
      @PathVariable("origin") String origin,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to)
  {
    return ok(animalService.findByOriginAndTimeRange(origin, from, to));
  }

  @GetMapping("/species/{species}/time")
  public ResponseEntity<List<Animal>> findBySpeciesAndTimeRange(
      @PathVariable("species") String species,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to)
  {
    return ok(animalService.findBySpeciesAndTimeRange(species, from, to));
  }

  // ---------- Update ----------

  @PutMapping("/{id}")
  public ResponseEntity<Animal> updateAnimal(@PathVariable("id") int id, @RequestBody Animal animal)
  {
    if (animalService.findAnimalById(id).isEmpty())
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);

    animal.setId(id); // sørg for at id'et i URL'en bruges
    Animal updated = animalService.updateAnimal(animal);
    addLinks(updated);
    return new ResponseEntity<>(updated, HttpStatus.OK);
  }

  // ---------- Delete ----------

  @DeleteMapping("/{id}")
  public ResponseEntity<Animal> deleteAnimal(@PathVariable("id") int id)
  {
    if (animalService.findAnimalById(id).isEmpty())
      return new ResponseEntity<>(HttpStatus.NOT_FOUND);

    Animal deleted = animalService.deleteAnimal(id);
    return new ResponseEntity<>(deleted, HttpStatus.OK);
  }

  // ---------- Helpers ----------

  private ResponseEntity<List<Animal>> ok(List<Animal> animals)
  {
    animals.forEach(this::addSelfLink);
    return new ResponseEntity<>(animals, HttpStatus.OK);
  }

  private void addSelfLink(Animal a)
  {
    a.add(linkTo(methodOn(AnimalController.class).findAnimalById(a.getId())).withSelfRel());
  }

  private void addLinks(Animal a)
  {
    addSelfLink(a);
    a.add(linkTo(methodOn(AnimalController.class).findAll(0, 20)).withRel("all"));
  }


}
