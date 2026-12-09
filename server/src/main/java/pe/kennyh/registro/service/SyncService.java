package pe.kennyh.registro.service;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.registro.api.Dtos.*;
import pe.kennyh.registro.domain.Registro;
import pe.kennyh.registro.repository.RegistroRepository;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sincronización bidireccional:
 * <ul>
 *   <li><b>Subida</b>: upsert idempotente por UUID. Si el servidor tiene una versión más reciente
 *       (last-write-wins por {@code actualizadoEn}) se responde CONFLICTO con esa versión.</li>
 *   <li><b>Descarga</b>: cambios recibidos después de una marca de tiempo, paginados.</li>
 * </ul>
 */
@Service
public class SyncService {

    static final int LIMITE_DESCARGA = 500;

    private final RegistroRepository registros;
    private final Clock clock;

    public SyncService(RegistroRepository registros, Clock clock) {
        this.registros = registros;
        this.clock = clock;
    }

    @Transactional
    public SyncResponse subir(Long usuarioId, List<RegistroDto> entrantes) {
        long ahora = clock.millis();
        Map<String, Registro> existentes = registros.findByIdIn(entrantes.stream().map(RegistroDto::id).toList())
                .stream().collect(Collectors.toMap(Registro::getId, Function.identity()));

        List<ItemResultado> resultados = new ArrayList<>();
        for (RegistroDto dto : entrantes) {
            Registro actual = existentes.get(dto.id());
            if (actual != null && !actual.getUsuarioId().equals(usuarioId)) {
                // El UUID pertenece a otro usuario: no se revela ni se modifica (evita IDOR).
                resultados.add(new ItemResultado(dto.id(), ResultadoSync.RECHAZADO, null));
                continue;
            }
            if (actual != null && actual.getActualizadoEn() > dto.actualizadoEn()) {
                resultados.add(new ItemResultado(dto.id(), ResultadoSync.CONFLICTO, RegistroDto.from(actual)));
                continue;
            }
            Registro r = actual != null ? actual : new Registro(dto.id(), usuarioId);
            r.actualizar(limpiar(dto.nombres()), limpiar(dto.apellidos()), dto.documento(), dto.telefono(),
                    vacioANull(dto.email()), limpiar(dto.distrito()), vacioANull(dto.observaciones()),
                    dto.creadoEn(), dto.actualizadoEn(), ahora);
            registros.save(r);
            resultados.add(new ItemResultado(dto.id(), ResultadoSync.ACEPTADO, null));
        }
        return new SyncResponse(resultados, ahora);
    }

    @Transactional(readOnly = true)
    public CambiosResponse cambiosDesde(Long usuarioId, long desde) {
        List<Registro> lote = registros.findByUsuarioIdAndRecibidoEnGreaterThanOrderByRecibidoEnAsc(
                usuarioId, desde, Limit.of(LIMITE_DESCARGA + 1));
        boolean hayMas = lote.size() > LIMITE_DESCARGA;
        List<Registro> pagina = hayMas ? lote.subList(0, LIMITE_DESCARGA) : lote;
        // Si hay más, el cliente continúa desde el último recibido (menos 1 ms para no perder registros
        // con la misma marca de tiempo; los repetidos se descartan porque el upsert es idempotente).
        long marca = hayMas ? pagina.get(pagina.size() - 1).getRecibidoEn() - 1 : clock.millis();
        return new CambiosResponse(pagina.stream().map(RegistroDto::from).toList(), marca, hayMas);
    }

    private static String limpiar(String s) {
        return s.trim().replaceAll("\\s+", " ");
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
