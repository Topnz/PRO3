package main.slaughterhouse.server.assembler;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.server.assembler.model.PartModel;
import main.slaughterhouse.server.controller.AnimalController;
import main.slaughterhouse.server.controller.PartController;
import main.slaughterhouse.server.controller.TrayController;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static main.slaughterhouse.server.controller.TimeMapper.toLocalDateTime;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Part -> PartModel with links to itself, the animal it was cut from, all
 * parts of that animal and - when it lies on one - its tray.
 */
@Component
public class PartModelAssembler implements RepresentationModelAssembler<Part, PartModel>
{
  @Override
  public PartModel toModel(Part part)
  {
    PartModel model = new PartModel(part.getPartId(), part.getAnimalId(), part.getPartType(),
        part.getPartWeight(), toLocalDateTime(part.getRegistrationTime()), part.getTrayId())
        .add(linkTo(methodOn(PartController.class).getPart(part.getPartId())).withSelfRel())
        .add(linkTo(methodOn(AnimalController.class).getAnimal(part.getAnimalId()))
            .withRel("animal"))
        .add(linkTo(methodOn(PartController.class).getPartsByAnimal(part.getAnimalId()))
            .withRel("animalParts"));

    if (part.getTrayId() != null)
    {
      model.add(linkTo(methodOn(TrayController.class).getTray(part.getTrayId()))
          .withRel("tray"));
    }
    return model;
  }
}
