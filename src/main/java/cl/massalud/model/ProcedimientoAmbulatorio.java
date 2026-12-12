package cl.massalud.model;

import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.NivelComplejidad;
import java.time.LocalDateTime;

public class ProcedimientoAmbulatorio extends AtencionMedica implements GestionableAgenda{
    private static final int TARIFA_BASE = 35000;
    private static final int COSTO_POR_INSUMO = 4500;
    private static final int RECARGO_COMPLEJIDAD_MEDIA = 10000;
    private static final int MINUTOS_EXTRA_COMPLEJIDAD_MEDIA = 10;

    private NivelComplejidad complejidad;
    private int cantidadInsumos;

    public ProcedimientoAmbulatorio(
            String codigoAtencion,
            LocalDateTime fechaHora,
            int duracionBaseMinutos,
            String nombreProfesional,
            String motivoConsulta,
            Paciente paciente,
            NivelComplejidad complejidad,
            int cantidadInsumos) throws ValidacionAtencionException {

        super(codigoAtencion, fechaHora, duracionBaseMinutos, nombreProfesional, motivoConsulta, paciente);
        setComplejidad(complejidad);
        setCantidadInsumos(cantidadInsumos);
    }

    @Override
    protected String getPrefijoCodigoEsperado() {
        return "PRO";
    }

    @Override
    public String getTipoAtencion() {
        return "Procedimiento Ambulatorio";
    }

    @Override
    public int calcularCostoTotal() {
        int total = TARIFA_BASE + (cantidadInsumos * COSTO_POR_INSUMO);
        if (complejidad == NivelComplejidad.MEDIA) {
            total += RECARGO_COMPLEJIDAD_MEDIA;
        }
        return total;
    }

    @Override
    public int calcularDuracionTotal() {
        return getDuracionBaseMinutos() + (complejidad == NivelComplejidad.MEDIA ? MINUTOS_EXTRA_COMPLEJIDAD_MEDIA : 0);
    }

    @Override
    public String obtenerRequisitosPreparacion() {
        return "Procedimiento complejidad " + complejidad.toString() +
                " — Preparar bandeja con " + cantidadInsumos + " insumo(s) clínico(s) en box.";
    }

    public NivelComplejidad getComplejidad() {
        return complejidad;
    }

    public void setComplejidad(NivelComplejidad complejidad) throws ValidacionAtencionException {
        if (complejidad == null) {
            throw new ValidacionAtencionException("Debe indicar el nivel de complejidad del procedimiento.");
        }
        this.complejidad = complejidad;
    }

    public int getCantidadInsumos() {
        return cantidadInsumos;
    }

    public void setCantidadInsumos(int cantidadInsumos) throws ValidacionAtencionException {
        if (cantidadInsumos < 1 || cantidadInsumos > 20) {
            throw new ValidacionAtencionException(
                    "La cantidad de insumos clínicos debe estar entre 1 y 20 unidades."
            );
        }
        this.cantidadInsumos = cantidadInsumos;
    }
}
