package cl.massalud.model.enums;

public enum ModalidadAtencion {
    PRESENCIAL("Presencial"),
    TELEMEDICINA("Telemedicina");

    private final String descripcion;
    ModalidadAtencion(String descripcion) { this.descripcion = descripcion; }
    @Override public String toString() { return descripcion; }
}
