package pe.kennyh.registro.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import pe.kennyh.registro.api.Dtos.LoginRequest;
import pe.kennyh.registro.api.Dtos.LoginResponse;
import pe.kennyh.registro.domain.Usuario;
import pe.kennyh.registro.repository.UsuarioRepository;
import pe.kennyh.registro.security.JwtService;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    /** Hash ficticio para que el tiempo de respuesta no revele si el usuario existe. */
    private static final String HASH_SENUELO = "$2a$12$itR4Td4nWUQVxKIiKufNturcTJOk9EIZGDFdk4FyB/kStsvt.8jom";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        Usuario u = usuarios.findByUsername(req.username()).filter(Usuario::isActivo).orElse(null);
        boolean ok = encoder.matches(req.password(), u != null ? u.getPasswordHash() : HASH_SENUELO);
        if (u == null || !ok) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos");
        }
        return new LoginResponse(jwt.generar(u.getUsername()), u.getUsername(), u.getNombreCompleto(),
                jwt.getExpiracionSegundos());
    }

    /** Usado por la app para comprobar conectividad con el servidor. */
    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of("estado", "ok");
    }
}
