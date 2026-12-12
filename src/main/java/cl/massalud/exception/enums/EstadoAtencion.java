package cl.massalud.exception.enums;

import cl.massalud.exception.ReglaNegocioException;

public enum EstadoAtencion {
    AGENDADA("Agendada"),
    EN_ESPERA("En espera"),
    EN_ATENCION("En atención"),
    FINALIZADA("Finalizada");

    private final String etiqueta;

    EstadoAtencion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public EstadoAtencion siguiente() throws ReglaNegocioException {
        return switch (this) {
            case AGENDADA -> EN_ESPERA;
            case EN_ESPERA -> EN_ATENCION;
            case EN_ATENCION -> FINALIZADA;
            case FINALIZADA -> throw new ReglaNegocioException(
                    "La atención ya se encuentra FINALIZADA y no puede avanzar a otro estado."
            );
        };
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
