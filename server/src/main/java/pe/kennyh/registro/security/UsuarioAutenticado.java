package pe.kennyh.registro.security;

/** Principal disponible en los controladores mediante {@code @AuthenticationPrincipal}. */
public record UsuarioAutenticado(Long id, String username) {
}
