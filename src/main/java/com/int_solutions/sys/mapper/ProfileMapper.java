package com.int_solutions.sys.mapper;

import com.int_solutions.sys.dto.userDto.ProfileResponseDto;
import com.int_solutions.sys.dto.userDto.ProfileUpdateRequestDto;
import com.int_solutions.sys.entity.user.Person;
import com.int_solutions.sys.entity.user.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProfileMapper {

    @Mapping(source = "usuario.usuarioId", target = "usuarioId")
    @Mapping(source = "usuario.nombreUsuario", target = "nombreUsuario")
    @Mapping(source = "rol", target = "rol")
    @Mapping(source = "persona.nombres", target = "nombres")
    @Mapping(source = "persona.apellidos", target = "apellidos")
    @Mapping(source = "persona.identificacion", target = "identificacion")
    @Mapping(source = "usuario.correo", target = "correo")
    @Mapping(source = "persona.telefono", target = "telefono")
    @Mapping(source = "persona.direccion", target = "direccion")
    @Mapping(source = "usuario.fotoUsuario", target = "fotoUsuario")
    ProfileResponseDto toResponseDto(User usuario, Person persona, String rol);

    @Mapping(target = "identificacion", ignore = true)
    @Mapping(target = "nombres", expression = "java(request.getNombres().trim())")
    @Mapping(target = "apellidos", expression = "java(request.getApellidos().trim())")
    @Mapping(target = "telefono", expression = "java(request.getTelefono().trim())")
    @Mapping(target = "direccion", expression = "java(request.getDireccion().trim())")
    void actualizarPersonaDesdeDto(ProfileUpdateRequestDto request, @MappingTarget Person persona);
}