package pe.kennyh.registro.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import pe.kennyh.registro.api.Dtos.CambiosResponse;
import pe.kennyh.registro.api.Dtos.SyncRequest;
import pe.kennyh.registro.api.Dtos.SyncResponse;
import pe.kennyh.registro.security.UsuarioAutenticado;
import pe.kennyh.registro.service.SyncService;

@RestController
@RequestMapping("/api/registros")
@Validated
public class RegistroController {

    private final SyncService sync;

    public RegistroController(SyncService sync) {
        this.sync = sync;
    }

    /** Recibe un lote de registros creados o editados sin conexión. */
    @PostMapping("/sync")
    public SyncResponse subir(@Valid @RequestBody SyncRequest req, @AuthenticationPrincipal UsuarioAutenticado u) {
        return sync.subir(u.id(), req.registros());
    }

    /** Devuelve los cambios del usuario recibidos después de {@code desde} (epoch millis). */
    @GetMapping("/cambios")
    public CambiosResponse cambios(@RequestParam(defaultValue = "0") @PositiveOrZero long desde,
                                   @AuthenticationPrincipal UsuarioAutenticado u) {
        return sync.cambiosDesde(u.id(), desde);
    }
}
