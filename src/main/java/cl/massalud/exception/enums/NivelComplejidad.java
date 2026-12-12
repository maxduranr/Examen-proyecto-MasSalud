package cl.massalud.exception.enums;

public enum NivelComplejidad {
    BAJA("Baja"),
    MEDIA("Media");

    private final String descripcion;
    NivelComplejidad(String descripcion) { this.descripcion = descripcion; }
    @Override public String toString() { return descripcion; }
}
