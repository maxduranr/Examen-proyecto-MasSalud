package cl.massalud.exception.enums;

public enum CategoriaExamen {
    LABORATORIO_SANGRE("Laboratorio Sangre"),
    IMAGENOLOGIA("Imagenología"),
    CARDIOLOGIA("Cardiología");

    private final String descripcion;
    CategoriaExamen(String descripcion) { this.descripcion = descripcion; }
    @Override public String toString() { return descripcion; }
}
