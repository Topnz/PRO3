package main.slaughterhouse.server.controller;

import jakarta.validation.Valid;
import main.slaughterhouse.server.assembler.PartModelAssembler;
import main.slaughterhouse.server.assembler.model.PartModel;
import main.slaughterhouse.server.controller.request.CreatePartRequest;
import main.slaughterhouse.server.controller.request.MovePartRequest;
import main.slaughterhouse.server.service.PartServiceInterface;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Station 2: the parts an animal is cut into, and moving them on and off
 * trays. /api/parts
 */
@RestController
@RequestMapping("/api")
public class PartController
{
  private final PartServiceInterface partService;
  private final PartModelAssembler partModelAssembler;

  public PartController(PartServiceInterface partService, PartModelAssembler partModelAssembler)
  {
    this.partService = partService;
    this.partModelAssembler = partModelAssembler;
  }

  // ---------- Read ----------

  @GetMapping("/parts/{id}")
  public ResponseEntity<PartModel> getPart(@PathVariable int id)
  {
    return partService.findPartById(id)
        .map(partModelAssembler::toModel)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @GetMapping(value = "/parts", params = "animalId")
  public ResponseEntity<CollectionModel<PartModel>> getPartsByAnimal(@RequestParam int animalId)
  {
    return ResponseEntity.ok(
        partModelAssembler.toCollectionModel(partService.findByAnimalId(animalId))
            .add(linkTo(methodOn(PartController.class).getPartsByAnimal(animalId))
                .withSelfRel()));
  }

  @GetMapping(value = "/parts", params = "trayId")
  public ResponseEntity<CollectionModel<PartModel>> getPartsByTray(@RequestParam int trayId)
  {
    return ResponseEntity.ok(
        partModelAssembler.toCollectionModel(partService.findByTrayId(trayId))
            .add(linkTo(methodOn(PartController.class).getPartsByTray(trayId))
                .withSelfRel()));
  }

  // ---------- Create ----------

  @PostMapping("/parts")
  public ResponseEntity<PartModel> registerPart(@Valid @RequestBody CreatePartRequest request)
  {
    PartModel partModel = partModelAssembler.toModel(
        partService.registerPart(request.animalId(), request.partType(), request.weight(),
            request.trayId()));
    return ResponseEntity.created(partModel.getRequiredLink(IanaLinkRelations.SELF).toUri())
        .body(partModel);
  }

  // ---------- Update: tray ----------

  @PutMapping("/parts/{id}/tray")
  public ResponseEntity<PartModel> putPartInTray(@PathVariable int id,
      @Valid @RequestBody MovePartRequest request)
  {
    return ResponseEntity.ok(
        partModelAssembler.toModel(partService.putPartInTray(id, request.trayId())));
  }

  @DeleteMapping("/parts/{id}/tray")
  public ResponseEntity<PartModel> removePartFromTray(@PathVariable int id)
  {
    return ResponseEntity.ok(partModelAssembler.toModel(partService.removePartFromTray(id)));
  }

  // ---------- Delete ----------

  @DeleteMapping("/parts/{id}")
  public ResponseEntity<Void> deletePart(@PathVariable int id)
  {
    if (partService.findPartById(id).isEmpty())
      return ResponseEntity.notFound().build();

    partService.deletePart(id);
    return ResponseEntity.noContent().build();
  }
}
