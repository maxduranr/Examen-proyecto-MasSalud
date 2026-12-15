package cl.massalud.model.enums;

public enum PrevisionSalud {
    FONASA("Fonasa"),
    ISAPRE("Isapre"),
    PARTICULAR("Particular");

    private final String descripcion;
    PrevisionSalud(String descripcion) { this.descripcion = descripcion; }
    @Override public String toString() { return descripcion; }
}
