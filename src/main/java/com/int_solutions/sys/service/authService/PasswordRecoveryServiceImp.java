package com.int_solutions.sys.service.authService;

import com.int_solutions.sys.dto.userDto.ForgotPasswordRequestDto;
import com.int_solutions.sys.dto.userDto.ResetPasswordRequestDto;
import com.int_solutions.sys.entity.user.PasswordResetToken;
import com.int_solutions.sys.entity.user.User;
import com.int_solutions.sys.repository.PasswordResetTokenRepository;
import com.int_solutions.sys.repository.UserRepository;
import com.int_solutions.sys.service.userService.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordRecoveryServiceImp implements PasswordRecoveryService {

    private static final long MINUTOS_EXPIRACION = 15;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public void solicitarRecuperacionContrasena(ForgotPasswordRequestDto request) {
        String correo = request.getCorreo().trim().toLowerCase();

        // Respuesta neutra: solo procesa si existe y está activo (evita enumeración de correos)
        userRepository.findByCorreo(correo)
                .filter(u -> Boolean.TRUE.equals(u.getEstadoCuenta()))
                .ifPresent(user -> {
                    passwordResetTokenRepository.invalidarTokensActivosPorUsuario(user.getUsuarioId());

                    String token = UUID.randomUUID().toString();
                    PasswordResetToken resetToken = PasswordResetToken.builder()
                            .token(token)
                            .usuario(user)
                            .fechaExpiracion(LocalDateTime.now().plusMinutes(MINUTOS_EXPIRACION))
                            .usado(false)
                            .build();

                    passwordResetTokenRepository.save(resetToken);
                    emailService.enviarRecuperacionContrasena(user.getCorreo(), user.getNombreUsuario(), token);
                    log.info("Token de recuperación emitido para usuario [{}]", user.getNombreUsuario());
                });
    }

    @Override
    @Transactional
    public void restablecerContrasena(ResetPasswordRequestDto request) {
        if (!request.getNuevaContrasenia().equals(request.getConfirmacionContrasenia())) {
            throw new IllegalArgumentException("La nueva contraseña y su confirmación no coinciden.");
        }

        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getToken().trim())
                .orElseThrow(() -> new IllegalStateException(
                        "El enlace de recuperación ha expirado o ya ha sido utilizado. Por favor, solicite uno nuevo"
                ));

        if (resetToken.isUsado() || resetToken.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException(
                    "El enlace de recuperación ha expirado o ya ha sido utilizado. Por favor, solicite uno nuevo"
            );
        }

        User user = resetToken.getUsuario();
        if (passwordEncoder.matches(request.getNuevaContrasenia(), user.getContrasenia())) {
            throw new IllegalArgumentException("La nueva contraseña no puede ser igual a la contraseña actual.");
        }

        user.setContrasenia(passwordEncoder.encode(request.getNuevaContrasenia()));
        user.setRequiereCambioClave(false);
        user.setIntentosFallidos(0);
        user.setBloqueado(false);
        user.setFechaBloqueo(null);
        userRepository.save(user);

        resetToken.setUsado(true);
        passwordResetTokenRepository.save(resetToken);
        log.info("Contraseña restablecida exitosamente para usuario [{}]", user.getNombreUsuario());
    }
}