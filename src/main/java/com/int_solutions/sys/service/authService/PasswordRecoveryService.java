package com.int_solutions.sys.service.authService;
import com.int_solutions.sys.dto.userDto.ForgotPasswordRequestDto;
import com.int_solutions.sys.dto.userDto.ResetPasswordRequestDto;

public interface PasswordRecoveryService {
    void solicitarRecuperacionContrasena(ForgotPasswordRequestDto request);
    void restablecerContrasena(ResetPasswordRequestDto request);
}