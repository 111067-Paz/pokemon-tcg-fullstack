package ar.edu.utn.frc.tup.piii.dtos.card;

import java.util.List;
import java.util.UUID;

public record CardDTO(
    UUID id,
    String apiId,
    String name,
    String supertype,
    List<String> subtypes,
    String imageUrlSmall,
    String imageUrlLarge,
    String setCode,
    String setName
) {}
