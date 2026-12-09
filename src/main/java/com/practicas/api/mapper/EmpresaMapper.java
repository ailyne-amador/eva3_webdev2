package com.practicas.api.mapper;

import com.practicas.api.dto.request.EmpresaRequest;
import com.practicas.api.dto.response.EmpresaResponse;
import com.practicas.api.model.Empresa;
import com.practicas.api.util.RutUtil;
import java.util.Locale;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = {Locale.class, RutUtil.class})
public interface EmpresaMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rut", expression = "java(RutUtil.formatear(request.rut()))")
    @Mapping(target = "correo", expression = "java(request.correo().trim().toLowerCase(Locale.ROOT))")
    Empresa toEntity(EmpresaRequest request);

    @Mapping(target = "rut", expression = "java(RutUtil.formatear(empresa.getRut()))")
    @Mapping(target = "correo", expression = "java(empresa.getCorreo().toLowerCase(Locale.ROOT))")
    EmpresaResponse toResponse(Empresa empresa);
}
