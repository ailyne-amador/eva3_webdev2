package com.practicas.api.mapper;

import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.ProfesorResponse;
import com.practicas.api.model.Profesor;
import com.practicas.api.util.RutUtil;
import java.util.Locale;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = {Locale.class, RutUtil.class})
public interface ProfesorMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "usuario", ignore = true)
    @Mapping(target = "rut", expression = "java(RutUtil.formatear(request.rut()))")
    @Mapping(target = "correo", expression = "java(request.correo().trim().toLowerCase(Locale.ROOT))")
    Profesor toEntity(ProfesorRequest request);

    @Mapping(target = "rut", expression = "java(RutUtil.formatear(profesor.getRut()))")
    @Mapping(target = "correo", expression = "java(profesor.getCorreo().toLowerCase(Locale.ROOT))")
    ProfesorResponse toResponse(Profesor profesor);
}
