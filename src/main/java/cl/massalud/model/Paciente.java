package cl.massalud.model;

import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.PrevisionSalud;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;


public class Paciente {
        private final String rut;
        private String nombreCompleto;
        private String telefono;
        private PrevisionSalud prevision;
        private final List<AtencionMedica> atenciones;

        public Paciente(String rut, String nombreCompleto, String telefono, PrevisionSalud prevision)
                throws ValidacionAtencionException {
            this.rut = validarYFormatearRut(rut);
            setNombreCompleto(nombreCompleto);
            setTelefono(telefono);
            setPrevision(prevision);
            this.atenciones = new ArrayList<>();
        }

        private String validarYFormatearRut(String rutInput) throws ValidacionAtencionException {
            if (rutInput == null || rutInput.trim().isEmpty()) {
                throw new ValidacionAtencionException("El RUT del paciente es obligatorio.");
            }
            String limpio = rutInput.trim().replace(".", "").toUpperCase();
            if (!limpio.matches("^\\d{7,8}-[0-9K]$")) {
                throw new ValidacionAtencionException(
                        "Formato de RUT inválido. Use el formato 12345678-9 o 12345678-K."
                );
            }

            String[] partes = limpio.split("-");
            int cuerpo = Integer.parseInt(partes[0]);
            char dvIngresado = partes[1].charAt(0);

            int m = 0, s = 1;
            for (; cuerpo != 0; cuerpo /= 10) {
                s = (s + cuerpo % 10 * (9 - m++ % 6)) % 11;
            }
            char dvEsperado = (char) (s != 0 ? s + 47 : 75);

            if (dvIngresado != dvEsperado) {
                throw new ValidacionAtencionException("El dígito verificador del RUT no es válido.");
            }
            return limpio;
        }

        public String getRut() {
            return rut;
        }

        public String getNombreCompleto() {
            return nombreCompleto;
        }

        public void setNombreCompleto(String nombreCompleto) throws ValidacionAtencionException {
            if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
                throw new ValidacionAtencionException("El nombre completo del paciente no puede quedar vacío.");
            }
            this.nombreCompleto = nombreCompleto.trim();
        }

        public String getTelefono() {
            return telefono;
        }

        public void setTelefono(String telefono) throws ValidacionAtencionException {
            if (telefono == null || !telefono.trim().matches("^\\d{9}$")) {
                throw new ValidacionAtencionException(
                        "El teléfono debe contener exactamente 9 dígitos numéricos (ej. 912345678)."
                );
            }
            this.telefono = telefono.trim();
        }

        public PrevisionSalud getPrevision() {
            return prevision;
        }

        public void setPrevision(PrevisionSalud prevision) throws ValidacionAtencionException {
            if (prevision == null) {
                throw new ValidacionAtencionException("Debe seleccionar una previsión de salud válida.");
            }
            this.prevision = prevision;
        }

        public void agregarAtencion(AtencionMedica atencion) {
            if (atencion != null && !this.atenciones.contains(atencion)) {
                this.atenciones.add(atencion);
            }
        }

        public List<AtencionMedica> getAtenciones() {
            return Collections.unmodifiableList(atenciones);
        }

        @Override
        public String toString() {
            return nombreCompleto + " (" + rut + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Paciente paciente)) return false;
            return Objects.equals(rut, paciente.rut);
        }

        @Override
        public int hashCode() {
            return Objects.hash(rut);
        }
}
