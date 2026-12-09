package pe.kennyh.registro.domain;

import jakarta.persistence.*;

/**
 * Registro de un cliente capturado en campo. Los tiempos se guardan en epoch millis (UTC)
 * para evitar problemas de zona horaria entre el dispositivo y el servidor.
 */
@Entity
@Table(name = "registro")
public class Registro {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 80)
    private String apellidos;

    @Column(nullable = false, length = 8)
    private String documento;

    @Column(nullable = false, length = 9)
    private String telefono;

    @Column(length = 120)
    private String email;

    @Column(nullable = false, length = 60)
    private String distrito;

    @Column(length = 500)
    private String observaciones;

    @Column(name = "creado_en", nullable = false)
    private long creadoEn;

    /** Momento de la última edición en el dispositivo; se usa para resolver conflictos. */
    @Column(name = "actualizado_en", nullable = false)
    private long actualizadoEn;

    /** Momento en que el servidor recibió el último cambio; se usa para la descarga incremental. */
    @Column(name = "recibido_en", nullable = false)
    private long recibidoEn;

    protected Registro() {
    }

    public Registro(String id, Long usuarioId) {
        this.id = id;
        this.usuarioId = usuarioId;
    }

    public void actualizar(String nombres, String apellidos, String documento, String telefono, String email,
                           String distrito, String observaciones, long creadoEn, long actualizadoEn,
                           long recibidoEn) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.documento = documento;
        this.telefono = telefono;
        this.email = email;
        this.distrito = distrito;
        this.observaciones = observaciones;
        this.creadoEn = creadoEn;
        this.actualizadoEn = actualizadoEn;
        this.recibidoEn = recibidoEn;
    }

    public String getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public String getDocumento() { return documento; }
    public String getTelefono() { return telefono; }
    public String getEmail() { return email; }
    public String getDistrito() { return distrito; }
    public String getObservaciones() { return observaciones; }
    public long getCreadoEn() { return creadoEn; }
    public long getActualizadoEn() { return actualizadoEn; }
    public long getRecibidoEn() { return recibidoEn; }
}
