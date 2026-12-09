package pe.kennyh.registro.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.kennyh.registro.domain.Registro;

import java.util.Collection;
import java.util.List;

public interface RegistroRepository extends JpaRepository<Registro, String> {

    List<Registro> findByIdIn(Collection<String> ids);

    /** Cambios del usuario posteriores a la última sincronización, en orden de llegada. */
    List<Registro> findByUsuarioIdAndRecibidoEnGreaterThanOrderByRecibidoEnAsc(Long usuarioId, long desde, Limit limit);
}
