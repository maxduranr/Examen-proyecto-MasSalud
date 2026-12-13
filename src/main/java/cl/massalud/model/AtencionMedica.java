package cl.massalud.model;

import cl.massalud.exception.ReglaNegocioException;
import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.EstadoAtencion;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

public abstract class AtencionMedica {
    private static final LocalTime HORA_APERTURA = LocalTime.of(8, 0);
    private static final LocalTime HORA_CIERRE = LocalTime.of(20, 0);
    private static final int ANIO_MINIMO=2026;
    private static final int ANIO_MAXIMO=2027;

    private final String codigoAtencion; // C5: Inmutable una vez registrado
    private LocalDateTime fechaHora;
    private int duracionBaseMinutos;
    private String nombreProfesional;
    private String motivoConsulta;
    private EstadoAtencion estado;
    private Paciente paciente;

    protected AtencionMedica(
            String codigoAtencion,
            LocalDateTime fechaHora,
            int duracionBaseMinutos,
            String nombreProfesional,
            String motivoConsulta,
            Paciente paciente) throws ValidacionAtencionException {

        this.codigoAtencion = validarFormatoCodigo(codigoAtencion);
        setFechaHora(fechaHora);
        setDuracionBaseMinutos(duracionBaseMinutos);
        setNombreProfesional(nombreProfesional);
        setMotivoConsulta(motivoConsulta);
        setPaciente(paciente);
        this.estado = EstadoAtencion.AGENDADA; // C6: Siempre inicia en el primer estado
        this.paciente.agregarAtencion(this);
    }

    /**
     * Cada subclase define el prefijo válido para su identificador (C5).
     */
    protected abstract String getPrefijoCodigoEsperado();

    /**
     * Cálculo polimórfico del costo de la atención en pesos chilenos (C2).
     */
    public abstract int calcularCostoTotal();

    /**
     * Retorna el nombre descriptivo del tipo de atención para vistas y reportes.
     */
    public abstract String getTipoAtencion();

    private String validarFormatoCodigo(String codigo) throws ValidacionAtencionException {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new ValidacionAtencionException("El código de atención es obligatorio.");
        }
        String normalizado = codigo.trim().toUpperCase();
        String regex = "^" + getPrefijoCodigoEsperado() + "-\\d{4}$";
        if (!normalizado.matches(regex)) {
            throw new ValidacionAtencionException(
                    "Código inválido. Para " + getTipoAtencion() +
                            " debe tener formato " + getPrefijoCodigoEsperado() + "-0000."
            );
        }
        return normalizado;
    }

    public void avanzarEstado() throws ReglaNegocioException {
        this.estado = this.estado.siguiente();
    }

    // Método controlado para reconstruir el estado desde la base de datos (DAO)
    public void establecerEstadoDesdeBD(EstadoAtencion estadoBD) {
        if (estadoBD != null) {
            this.estado = estadoBD;
        }
    }

    public String getCodigoAtencion() {
        return codigoAtencion;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) throws ValidacionAtencionException {
        if (fechaHora == null) {
            throw new ValidacionAtencionException("La fecha y hora de la atención son obligatorias.");
        }
        int anio = fechaHora.getYear();
        if (anio < ANIO_MINIMO || anio > ANIO_MAXIMO) {
            throw new ValidacionAtencionException(
                    "El año de la fecha debe estar entre " + ANIO_MINIMO + " y " + ANIO_MAXIMO + "."
            );
        }
        LocalTime hora = fechaHora.toLocalTime();
        if (hora.isBefore(HORA_APERTURA) || hora.isAfter(HORA_CIERRE)) {
            throw new ValidacionAtencionException(
                    "La hora agendada debe estar dentro del horario de atención (08:00 a 20:00 hrs)."
            );
        }
        this.fechaHora = fechaHora;
    }

    public int getDuracionBaseMinutos() {
        return duracionBaseMinutos;
    }

    public void setDuracionBaseMinutos(int duracionBaseMinutos) throws ValidacionAtencionException {
        if (duracionBaseMinutos < 15 || duracionBaseMinutos > 180) {
            throw new ValidacionAtencionException(
                    "La duración base debe estar entre 15 y 180 minutos."
            );
        }
        this.duracionBaseMinutos = duracionBaseMinutos;
    }

    public String getNombreProfesional() {
        return nombreProfesional;
    }

    public void setNombreProfesional(String nombreProfesional) throws ValidacionAtencionException {
        if (nombreProfesional == null || nombreProfesional.trim().isEmpty()) {
            throw new ValidacionAtencionException("El nombre del profesional asignado es obligatorio.");
        }
        this.nombreProfesional = nombreProfesional.trim();
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    public void setMotivoConsulta(String motivoConsulta) throws ValidacionAtencionException {
        if (motivoConsulta == null || motivoConsulta.trim().isEmpty()) {
            throw new ValidacionAtencionException("El motivo de consulta no puede quedar vacío.");
        }
        this.motivoConsulta = motivoConsulta.trim();
    }

    public EstadoAtencion getEstado() {
        return estado;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) throws ValidacionAtencionException {
        if (paciente == null) {
            throw new ValidacionAtencionException("Toda atención médica debe estar asociada a un paciente.");
        }
        this.paciente = paciente;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AtencionMedica that)) return false;
        return Objects.equals(codigoAtencion, that.codigoAtencion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoAtencion);
    }
}
