package main.slaughterhouse.server.assembler;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.server.assembler.model.AnimalModel;
import main.slaughterhouse.server.controller.AnimalController;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static main.slaughterhouse.server.controller.TimeMapper.toLocalDateTime;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component public class AnimalModelAssembler
    implements RepresentationModelAssembler<Animal, AnimalModel>
  {
    @Override public AnimalModel toModel(Animal animal)
    {
      // Animal uses weight 0 for "not weighed yet"; JSON shows null instead.
      Float weight = animal.getSpecies() == null && animal.getWeight() == 0
          ? null : animal.getWeight();

      return new AnimalModel(animal.getAnimalId(), toLocalDateTime(animal.getArrivalTime()),
          animal.getSpecies(), toLocalDateTime(animal.getRegistrationTime()),
          weight, animal.getOrigin())
          .add(linkTo(
              methodOn(AnimalController.class).getAnimal(animal.getAnimalId())).withSelfRel())
          .add(linkTo(methodOn(AnimalController.class).getAnimals(0, 20)).withRel(
              "animals"));
    }
  }
