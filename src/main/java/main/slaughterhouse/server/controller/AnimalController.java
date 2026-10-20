package main.slaughterhouse.server.controller;

import jakarta.validation.Valid;
import main.slaughterhouse.server.assembler.AnimalModelAssembler;
import main.slaughterhouse.server.assembler.model.AnimalModel;
import main.slaughterhouse.server.controller.request.CreateAnimalRequest;
import main.slaughterhouse.server.controller.request.UpdateAnimalRequest;
import main.slaughterhouse.server.service.AnimalServiceInterface;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

import static main.slaughterhouse.server.controller.TimeMapper.toDateTime;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api")
public class AnimalController
{
  private final AnimalServiceInterface animalService;
  private final AnimalModelAssembler animalModelAssembler;

  public AnimalController(AnimalServiceInterface animalService,
      AnimalModelAssembler animalModelAssembler)
  {
    this.animalService = animalService;
    this.animalModelAssembler = animalModelAssembler;
  }

  // ---------- Read ----------

  @GetMapping("/animals")
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimals(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(animalService.findAll(page, size))
            .add(linkTo(methodOn(AnimalController.class).getAnimals(page, size))
                .withSelfRel()));
  }

  @GetMapping("/animals/{id}")
  public ResponseEntity<AnimalModel> getAnimal(@PathVariable int id)
  {
    return animalService.findAnimalById(id)
        .map(animalModelAssembler::toModel)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @GetMapping(value = "/animals", params = "species")
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsBySpecies(
      @RequestParam String species)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(animalService.findBySpecies(species))
            .add(linkTo(methodOn(AnimalController.class).getAnimalsBySpecies(species))
                .withSelfRel()));
  }

  @GetMapping(value = "/animals", params = "origin")
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsByOrigin(
      @RequestParam String origin)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(animalService.findByOrigin(origin))
            .add(linkTo(methodOn(AnimalController.class).getAnimalsByOrigin(origin))
                .withSelfRel()));
  }

  @GetMapping(value = "/animals", params = {"minWeight", "maxWeight"})
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsByWeightRange(
      @RequestParam int minWeight, @RequestParam int maxWeight)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(
                animalService.findByWeightRange(minWeight, maxWeight))
            .add(linkTo(methodOn(AnimalController.class)
                .getAnimalsByWeightRange(minWeight, maxWeight)).withSelfRel()));
  }

  @GetMapping(value = "/animals", params = {"arrivedFrom", "arrivedTo"})
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsByArrival(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedTo)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(
                animalService.findByArrivalTimeRange(arrivedFrom, arrivedTo))
            .add(linkTo(methodOn(AnimalController.class)
                .getAnimalsByArrival(arrivedFrom, arrivedTo)).withSelfRel()));
  }

  @GetMapping(value = "/animals", params = {"registeredFrom", "registeredTo"})
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsByRegistration(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime registeredFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime registeredTo)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(
                animalService.findByRegistrationTimeRange(registeredFrom, registeredTo))
            .add(linkTo(methodOn(AnimalController.class)
                .getAnimalsByRegistration(registeredFrom, registeredTo)).withSelfRel()));
  }

  @GetMapping(value = "/animals", params = {"origin", "arrivedFrom", "arrivedTo"})
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsByOriginAndTime(
      @RequestParam String origin,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedTo)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(
                animalService.findByOriginAndTimeRange(origin, arrivedFrom, arrivedTo))
            .add(linkTo(methodOn(AnimalController.class)
                .getAnimalsByOriginAndTime(origin, arrivedFrom, arrivedTo)).withSelfRel()));
  }

  @GetMapping(value = "/animals", params = {"species", "arrivedFrom", "arrivedTo"})
  public ResponseEntity<CollectionModel<AnimalModel>> getAnimalsBySpeciesAndTime(
      @RequestParam String species,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime arrivedTo)
  {
    return ResponseEntity.ok(
        animalModelAssembler.toCollectionModel(
                animalService.findBySpeciesAndTimeRange(species, arrivedFrom, arrivedTo))
            .add(linkTo(methodOn(AnimalController.class)
                .getAnimalsBySpeciesAndTime(species, arrivedFrom, arrivedTo)).withSelfRel()));
  }

  // ---------- Create ----------

  @PostMapping("/animals")
  public ResponseEntity<AnimalModel> createAnimal(
      @Valid @RequestBody CreateAnimalRequest createAnimalRequest)
  {
    AnimalModel animalModel = animalModelAssembler.toModel(
        animalService.createAnimal(
            toDateTime(createAnimalRequest.arrivalTime()),
            createAnimalRequest.species(),
            createAnimalRequest.weightOrZero(),
            createAnimalRequest.origin()));
    return ResponseEntity.created(
            animalModel.getRequiredLink(IanaLinkRelations.SELF).toUri())
        .body(animalModel);
  }

  // ---------- Update ----------

  @PutMapping("/animals/{id}")
  public ResponseEntity<AnimalModel> updateAnimal(
      @PathVariable int id,
      @Valid @RequestBody UpdateAnimalRequest request)
  {
    return animalService.findAnimalById(id)
        .map(animal -> {
          animal.setArrivalTime(toDateTime(request.arrivalTime()));
          animal.setSpecies(request.species());
          animal.setWeight(request.weightOrZero());
          animal.setOrigin(request.origin());

          return ResponseEntity.ok(
              animalModelAssembler.toModel(
                  animalService.updateAnimal(animal)));
        })
        .orElse(ResponseEntity.notFound().build());
  }

  // ---------- Delete ----------

  @DeleteMapping("/animals/{id}")
  public ResponseEntity<Void> deleteAnimal(@PathVariable int id)
  {
    if (animalService.findAnimalById(id).isEmpty())
      return ResponseEntity.notFound().build();

    animalService.deleteAnimal(id);
    return ResponseEntity.noContent().build();
  }
}