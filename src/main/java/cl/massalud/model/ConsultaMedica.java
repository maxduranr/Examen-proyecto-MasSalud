package cl.massalud.model;

import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.EspecialidadConsulta;
import cl.massalud.exception.enums.ModalidadAtencion;
import java.time.LocalDateTime;

public class ConsultaMedica extends AtencionMedica{
    private static final int TARIFA_BASE = 22000;
    private static final int DESCUENTO_TELEMEDICINA = 4000;
    private static final int RECARGO_ESPECIALIDAD = 5000;

    private EspecialidadConsulta especialidad;
    private ModalidadAtencion modalidad;

    public ConsultaMedica(
            String codigoAtencion,
            LocalDateTime fechaHora,
            int duracionBaseMinutos,
            String nombreProfesional,
            String motivoConsulta,
            Paciente paciente,
            EspecialidadConsulta especialidad,
            ModalidadAtencion modalidad) throws ValidacionAtencionException {

        super(codigoAtencion, fechaHora, duracionBaseMinutos, nombreProfesional, motivoConsulta, paciente);
        setEspecialidad(especialidad);
        setModalidad(modalidad);
    }

    @Override
    protected String getPrefijoCodigoEsperado() {
        return "CON";
    }

    @Override
    public String getTipoAtencion() {
        return "Consulta Médica";
    }

    @Override
    public int calcularCostoTotal() {
        int total = TARIFA_BASE;
        if (modalidad == ModalidadAtencion.TELEMEDICINA) {
            total -= DESCUENTO_TELEMEDICINA;
        }
        if (especialidad == EspecialidadConsulta.PEDIATRIA || especialidad == EspecialidadConsulta.GERIATRIA) {
            total += RECARGO_ESPECIALIDAD;
        }
        return total;
    }

    public EspecialidadConsulta getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(EspecialidadConsulta especialidad) throws ValidacionAtencionException {
        if (especialidad == null) {
            throw new ValidacionAtencionException("Debe seleccionar una especialidad médica.");
        }
        this.especialidad = especialidad;
    }

    public ModalidadAtencion getModalidad() {
        return modalidad;
    }

    public void setModalidad(ModalidadAtencion modalidad) throws ValidacionAtencionException {
        if (modalidad == null) {
            throw new ValidacionAtencionException("Debe seleccionar una modalidad de atención.");
        }
        this.modalidad = modalidad;
    }
}
