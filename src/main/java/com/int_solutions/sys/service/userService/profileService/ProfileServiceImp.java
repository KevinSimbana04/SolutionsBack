package com.int_solutions.sys.service.userService.profileService;

import com.int_solutions.sys.dto.userDto.ChangePasswordRequestDto;
import com.int_solutions.sys.dto.userDto.ProfileResponseDto;
import com.int_solutions.sys.dto.userDto.ProfileUpdateRequestDto;
import com.int_solutions.sys.entity.user.Customer;
import com.int_solutions.sys.entity.user.Employee;
import com.int_solutions.sys.entity.user.Person;
import com.int_solutions.sys.entity.user.User;
import com.int_solutions.sys.mapper.ProfileMapper;
import com.int_solutions.sys.repository.CustomerRepository;
import com.int_solutions.sys.repository.EmployeeRepository;
import com.int_solutions.sys.repository.UserRepository;
import com.int_solutions.sys.service.userService.EmailService;
import com.int_solutions.sys.util.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileServiceImp implements ProfileService {

    private final SecurityContextHelper securityContextHelper;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final ProfileMapper profileMapper;

    @Override
    @Transactional(readOnly = true)
    public ProfileResponseDto obtenerMiPerfil() {
        User usuario = securityContextHelper.obtenerUsuarioEnSesion();
        Person persona = obtenerPersonaDeUsuario(usuario);
        String rol = usuario.getRoles().isEmpty()
                ? ""
                : usuario.getRoles().iterator().next().getNombreRol().name();

        return profileMapper.toResponseDto(usuario, persona, rol);
    }

    @Override
    @Transactional
    public ProfileResponseDto actualizarMiPerfil(ProfileUpdateRequestDto request) {
        User usuario = securityContextHelper.obtenerUsuarioEnSesion();

        Person persona = obtenerPersonaDeUsuario(usuario);
        if (persona == null) {
            throw new IllegalStateException("Perfil personal no encontrado.");
        }

        profileMapper.actualizarPersonaDesdeDto(request, persona);
        guardarPersona(persona);

        return obtenerMiPerfil();
    }

    @Override
    @Transactional
    public void cambiarContrasenia(ChangePasswordRequestDto request) {
        User usuario = securityContextHelper.obtenerUsuarioEnSesion();

        if (!passwordEncoder.matches(request.getContraseniaActual(), usuario.getContrasenia())) {
            throw new IllegalArgumentException("La contraseña actual ingresada es incorrecta");
        }
        if (!request.getNuevaContrasenia().equals(request.getConfirmacionContrasenia())) {
            throw new IllegalArgumentException("La nueva contraseña y su confirmación no coinciden");
        }
        if (passwordEncoder.matches(request.getNuevaContrasenia(), usuario.getContrasenia())) {
            throw new IllegalArgumentException("La nueva contraseña no puede ser igual a la actual");
        }

        usuario.setContrasenia(passwordEncoder.encode(request.getNuevaContrasenia()));
        userRepository.save(usuario);
        emailService.enviarNotificacionCambioClave(usuario.getCorreo(), usuario.getNombreUsuario());
    }

    private Person obtenerPersonaDeUsuario(User usuario) {
        return employeeRepository.findByUsuario_UsuarioId(usuario.getUsuarioId())
                .<Person>map(e -> e)
                .orElseGet(() -> customerRepository.findByUsuario_UsuarioId(usuario.getUsuarioId()).orElse(null));
    }
    private void guardarPersona(Person persona) {
        if (persona instanceof Employee empleado) {
            employeeRepository.save(empleado);
        } else if (persona instanceof Customer cliente) {
            customerRepository.save(cliente);
        }
    }
}
