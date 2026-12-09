package pe.kennyh.registro.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pe.kennyh.registro.domain.Usuario;
import pe.kennyh.registro.repository.UsuarioRepository;

/** Crea los promotores de ejemplo con la contraseña definida por variable de entorno. */
@Component
public class UsuarioInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String password;

    public UsuarioInitializer(UsuarioRepository usuarios, PasswordEncoder encoder,
                              @Value("${app.seed.password}") String password) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        crear("promotor1", "Ana Quispe Rojas");
        crear("promotor2", "Carlos Mendoza Huamán");
    }

    private void crear(String username, String nombre) {
        if (!usuarios.existsByUsername(username)) {
            usuarios.save(new Usuario(username, encoder.encode(password), nombre));
        }
    }
}
