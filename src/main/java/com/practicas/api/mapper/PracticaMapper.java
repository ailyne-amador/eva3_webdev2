package com.practicas.api.mapper;

import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.response.PracticaResponse;
import com.practicas.api.model.Practica;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(
        componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {EstudianteMapper.class, EmpresaMapper.class, ProfesorMapper.class})
public interface PracticaMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estudiante", ignore = true)
    @Mapping(target = "profesorSupervisor", ignore = true)
    Practica toEntity(PracticaRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "estudiante", ignore = true)
    @Mapping(target = "profesorSupervisor", ignore = true)
    @Mapping(target = "empresa", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void actualizar(PracticaUpdateRequest request, @MappingTarget Practica practica);


    PracticaResponse toResponse(Practica practica);
}
