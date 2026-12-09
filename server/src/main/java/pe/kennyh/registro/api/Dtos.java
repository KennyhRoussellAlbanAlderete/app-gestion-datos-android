package pe.kennyh.registro.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import pe.kennyh.registro.domain.Registro;

import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record LoginRequest(@NotBlank @Size(max = 50) String username,
                               @NotBlank @Size(max = 100) String password) {
    }

    public record LoginResponse(String token, String username, String nombreCompleto, long expiraEnSegundos) {
    }

    /** Registro tal como lo envía y recibe el dispositivo. */
    public record RegistroDto(
            @NotBlank @Pattern(regexp = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
                     message = "debe ser un UUID en minúsculas") String id,
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotBlank @Pattern(regexp = "^\\d{8}$", message = "DNI debe tener 8 dígitos") String documento,
            @NotBlank @Pattern(regexp = "^9\\d{8}$", message = "celular debe tener 9 dígitos y empezar con 9") String telefono,
            @Email @Size(max = 120) String email,
            @NotBlank @Size(max = 60) String distrito,
            @Size(max = 500) String observaciones,
            @Positive long creadoEn,
            @Positive long actualizadoEn) {

        public static RegistroDto from(Registro r) {
            return new RegistroDto(r.getId(), r.getNombres(), r.getApellidos(), r.getDocumento(), r.getTelefono(),
                    r.getEmail(), r.getDistrito(), r.getObservaciones(), r.getCreadoEn(), r.getActualizadoEn());
        }
    }

    public record SyncRequest(@NotNull @Size(max = 200) List<@Valid RegistroDto> registros) {
    }

    public enum ResultadoSync { ACEPTADO, CONFLICTO, RECHAZADO }

    /**
     * Resultado por registro. En caso de CONFLICTO se devuelve la versión del servidor
     * para que el dispositivo la reemplace.
     */
    public record ItemResultado(String id, ResultadoSync resultado, RegistroDto versionServidor) {
    }

    public record SyncResponse(List<ItemResultado> resultados, long servidorEn) {
    }

    public record CambiosResponse(List<RegistroDto> registros, long servidorEn, boolean hayMas) {
    }
}
