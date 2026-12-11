package cr.petmatchcr.acceso.controllers;

import cr.petmatchcr.acceso.dto.LoginRequest;
import cr.petmatchcr.acceso.dto.RegistroRequest;
import cr.petmatchcr.acceso.services.AuthService;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import cr.petmatchcr.security.JwtService;
import cr.petmatchcr.security.IntentosAccesoService;
import jakarta.servlet.http.HttpServletRequest;
/**
 * Versión 01
 * Autora: Daniela Morales
 *
 * Descripción: Controlador REST que expone los endpoints
 *  gestión de autenticación (registro, login y reactivaciones).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final IntentosAccesoService intentos;

    //  servicio de autenticación por constructor
    public AuthController(AuthService authService, JwtService jwtService,
                          IntentosAccesoService intentos) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.intentos = intentos;
    }
    /**
     *
     * validando previamente su identidad con el token de Google.
     */
    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@Valid @RequestBody RegistroRequest datosRegistro) {
        return authService.registrar(datosRegistro);
    }

    /**
     * Endpoint para el inicio de sesión.
     */
    @PostMapping("/login")
    public ResponseEntity<?> iniciarSesion(@Valid @RequestBody LoginRequest datosLogin,
                                           HttpServletRequest request) {
        String origen = request.getRemoteAddr();

        if (intentos.bloqueado(origen)) {
            return ResponseEntity.status(429)
                    .body(java.util.Map.of("error", "Demasiados intentos. Intente más tarde."));
        }

        ResponseEntity<?> resultado = authService.iniciarSesion(datosLogin);

        if (resultado.getStatusCode().is2xxSuccessful()) {
            intentos.exito(origen);
        } else {
            int estado = resultado.getStatusCode().value();

            if (estado == 401 || estado == 403 || estado == 404) {
                intentos.fallo(origen);
            }
        }

        return resultado;
    }

    /**
     * Endpoint para habilitar nuevamente una cuenta.
     */
    @PostMapping("/reactivar")
    public ResponseEntity<?> reactivar(@Valid @RequestBody LoginRequest datosReactivacion) {
        return authService.reactivar(datosReactivacion);
    }

    /**
     * Registro mediante correo y contrasena.
     */
    @PostMapping("/registro-local")
    public ResponseEntity<?> registrarLocal(@Valid @RequestBody cr.petmatchcr.acceso.dto.RegistroLocalRequest datos) {
        return authService.registrarLocal(datos);
    }

    /**
     * Inicio de sesion con control de intentos.
     */
    @PostMapping("/login-local")
    public ResponseEntity<?> iniciarSesionLocal(@Valid @RequestBody cr.petmatchcr.acceso.dto.LoginLocalRequest datos, HttpServletRequest request) {
        String origen = request.getRemoteAddr();
        if (intentos.bloqueado(origen)) {
            return ResponseEntity.status(429).body(java.util.Map.of("error", "Demasiados intentos. Intente mas tarde."));
        }

        ResponseEntity<?> resultado = authService.iniciarSesionLocal(datos);
        if (resultado.getStatusCode().is2xxSuccessful()) {
            intentos.exito(origen);
        } else if (resultado.getStatusCode().value() == 401 || resultado.getStatusCode().value() == 403) {
            intentos.fallo(origen);
        }
        return resultado;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(HttpServletRequest request) {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ") || header.substring(7).isBlank()) {
            return ResponseEntity.status(401).build();
        }

        try {
            jwtService.revocar(header.substring(7));
            return ResponseEntity.noContent().build();
        } catch (JwtException e) {
            return ResponseEntity.status(401).build();
        }
    }
}
