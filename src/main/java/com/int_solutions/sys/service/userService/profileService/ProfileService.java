package com.int_solutions.sys.service.userService.profileService;

import com.int_solutions.sys.dto.userDto.ChangePasswordRequestDto;
import com.int_solutions.sys.dto.userDto.ProfileResponseDto;
import com.int_solutions.sys.dto.userDto.ProfileUpdateRequestDto;

public interface ProfileService {
    ProfileResponseDto obtenerMiPerfil();
    ProfileResponseDto actualizarMiPerfil(ProfileUpdateRequestDto request);
    void cambiarContrasenia(ChangePasswordRequestDto request);
}
