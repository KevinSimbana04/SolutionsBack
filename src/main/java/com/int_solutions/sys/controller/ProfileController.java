package com.int_solutions.sys.controller;

import com.int_solutions.sys.dto.userDto.ChangePasswordRequestDto;
import com.int_solutions.sys.dto.userDto.ProfileResponseDto;
import com.int_solutions.sys.dto.userDto.ProfileUpdateRequestDto;
import com.int_solutions.sys.service.userService.profileService.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/perfil")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileResponseDto> obtenerMiPerfil() {
        return ResponseEntity.ok(profileService.obtenerMiPerfil());
    }

    @PutMapping
    public ResponseEntity<ProfileResponseDto> actualizarMiPerfil(@Valid @RequestBody ProfileUpdateRequestDto request) {
        return ResponseEntity.ok(profileService.actualizarMiPerfil(request));
    }

    @PatchMapping("/cambiar-clave")
    public ResponseEntity<?> cambiarContrasenia(@Valid @RequestBody ChangePasswordRequestDto request) {
        profileService.cambiarContrasenia(request);
        return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada exitosamente."));
    }
}
