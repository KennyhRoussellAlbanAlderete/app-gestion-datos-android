package pe.kennyh.registro.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.kennyh.registro.domain.Usuario;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);
}
