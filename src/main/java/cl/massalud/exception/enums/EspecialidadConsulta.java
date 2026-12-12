package cl.massalud.exception.enums;

public enum EspecialidadConsulta {
    MEDICINA_GENERAL("Medicina General"),
    PEDIATRIA("Pediatría"),
    GERIATRIA("Geriatría");

    private final String descripcion;
    EspecialidadConsulta(String descripcion) { this.descripcion = descripcion; }
    @Override public String toString() { return descripcion; }
}
