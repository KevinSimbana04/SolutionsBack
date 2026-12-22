package com.int_solutions.sys.aspect;

import com.int_solutions.sys.dto.authDto.AuthRequestDto;
import com.int_solutions.sys.dto.authDto.AuthResponseDto;
import com.int_solutions.sys.entity.audit.AuditLog;
import com.int_solutions.sys.service.auditService.AuditLogWriter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    private static final Pattern ID_EN_RUTA = Pattern.compile("/(\\d+|OT-\\d{4}-\\d+|TCK-\\d{4}-[A-Z0-9]+)(?:/|$)");

    private final AuditLogWriter auditLogWriter;

    @Around("execution(* com.int_solutions.sys.controller..*(..)) && !execution(* com.int_solutions.sys.controller.ChatbotController.*Stream*(..))")
    public Object auditAllControllers(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = obtenerRequestActual();
        String metodoHttp = request != null ? request.getMethod() : "UNKNOWN";

        if ("GET".equalsIgnoreCase(metodoHttp)) {
            return joinPoint.proceed();
        }

        String estado = "EXITO";
        Object resultado = null;

        try {
            resultado = joinPoint.proceed();
            return resultado;
        } catch (Throwable ex) {
            estado = "ERROR";
            throw ex;
        } finally {
            String ruta = request != null ? request.getRequestURI() : "";

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String usuario = (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName()))
                    ? auth.getName()
                    : "ANONIMO";

            String rol = (auth != null && auth.isAuthenticated())
                    ? auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(a -> a.startsWith("ROLE_"))
                    .map(a -> a.substring(5))
                    .findFirst()
                    .orElse("PUBLICO")
                    : "PUBLICO";

            String clase = joinPoint.getSignature().getDeclaringType().getSimpleName();
            String nombreMetodo = joinPoint.getSignature().getName();
            String modulo = clase.replace("Controller", "").toUpperCase();

            if ("AuthController".equals(clase) && "login".equals(nombreMetodo)) {
                if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof AuthResponseDto authRes) {
                    if (authRes.nombreUsuario() != null) usuario = authRes.nombreUsuario();
                    if (authRes.rol() != null) rol = authRes.rol();
                } else if (joinPoint.getArgs().length > 0 && joinPoint.getArgs()[0] instanceof AuthRequestDto req) {
                    if (req.getNombreUsuario() != null) usuario = req.getNombreUsuario();
                }
            }

            String accion = construirAccion(metodoHttp, clase, nombreMetodo, ruta, estado);

            auditLogWriter.saveAsync(AuditLog.builder()
                    .fecha(LocalDateTime.now())
                    .usuario(usuario)
                    .rol(rol)
                    .modulo(modulo)
                    .accion(accion)
                    .build());
        }
    }

    private String construirAccion(String metodoHttp, String clase, String nombreMetodo, String ruta, String estado) {
        if ("AuthController".equals(clase) && "login".equals(nombreMetodo)) {
            return "EXITO".equals(estado) ? "Inicio de sesión" : "Intento fallido de inicio de sesión";
        }
        if ("AuthController".equals(clase) && "logout".equals(nombreMetodo)) {
            return "Cierre de sesión";
        }

        String verbo = switch (metodoHttp) {
            case "POST" -> "Creó / ejecutó";
            case "PUT", "PATCH" -> "Editó / actualizó";
            case "DELETE" -> "Eliminó";
            default -> "Ejecutó";
        };

        Matcher matcher = ID_EN_RUTA.matcher(ruta);
        String recurso = matcher.find() ? " (ID: " + matcher.group(1) + ")" : "";
        String sufijo = "ERROR".equals(estado) ? " [ERROR]" : "";

        return verbo + " " + nombreMetodo + recurso + sufijo;
    }

    private HttpServletRequest obtenerRequestActual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return (attrs instanceof ServletRequestAttributes servletAttrs)
                ? servletAttrs.getRequest()
                : null;
    }
}
