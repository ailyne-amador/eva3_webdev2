package com.practicas.api.mapper;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.response.EstudianteResponse;
import com.practicas.api.model.Estudiante;
import com.practicas.api.util.RutUtil;
import java.util.Locale;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = {Locale.class, RutUtil.class})
public interface EstudianteMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "usuario", ignore = true)
    @Mapping(target = "rut", expression = "java(RutUtil.formatear(request.rut()))")
    @Mapping(target = "correo", expression = "java(request.correo().trim().toLowerCase(Locale.ROOT))")
    Estudiante toEntity(EstudianteRequest request);

    @Mapping(target = "rut", expression = "java(RutUtil.formatear(estudiante.getRut()))")
    @Mapping(target = "correo", expression = "java(estudiante.getCorreo().toLowerCase(Locale.ROOT))")
    EstudianteResponse toResponse(Estudiante estudiante);
}
