package cl.massalud.model;

import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.CategoriaExamen;
import java.time.LocalDateTime;

public class ExamenClinico extends AtencionMedica implements GestionableAgenda {
    private static final int TARIFA_BASE = 16000;
    private static final int RECARGO_IMAGENOLOGIA = 18000;
    private static final int RECARGO_AYUNO = 3000;
    private static final int MINUTOS_EXTRA_AYUNO = 5;

    private CategoriaExamen categoria;
    private boolean requiereAyuno;

    public ExamenClinico(
            String codigoAtencion,
            LocalDateTime fechaHora,
            int duracionBaseMinutos,
            String nombreProfesional,
            String motivoConsulta,
            Paciente paciente,
            CategoriaExamen categoria,
            boolean requiereAyuno) throws ValidacionAtencionException {

        super(codigoAtencion, fechaHora, duracionBaseMinutos, nombreProfesional, motivoConsulta, paciente);
        setCategoria(categoria);
        this.requiereAyuno = requiereAyuno;
    }

    @Override
    protected String getPrefijoCodigoEsperado() {
        return "EXA";
    }

    @Override
    public String getTipoAtencion() {
        return "Examen Clínico";
    }

    @Override
    public int calcularCostoTotal() {
        int total = TARIFA_BASE;
        if (categoria == CategoriaExamen.IMAGENOLOGIA) {
            total += RECARGO_IMAGENOLOGIA;
        }
        if (requiereAyuno) {
            total += RECARGO_AYUNO;
        }
        return total;
    }

    @Override
    public int calcularDuracionTotal() {
        return getDuracionBaseMinutos() + (requiereAyuno ? MINUTOS_EXTRA_AYUNO : 0);
    }

    @Override
    public String obtenerRequisitosPreparacion() {
        String base = "Examen de " + categoria.toString();
        return requiereAyuno
                ? base + " — Requiere ayuno de 8 horas y verificación previa en recepción."
                : base + " — Sin requisito de ayuno.";
    }

    public CategoriaExamen getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaExamen categoria) throws ValidacionAtencionException {
        if (categoria == null) {
            throw new ValidacionAtencionException("Debe seleccionar una categoría de examen clínico.");
        }
        this.categoria = categoria;
    }

    public boolean isRequiereAyuno() {
        return requiereAyuno;
    }

    public void setRequiereAyuno(boolean requiereAyuno) {
        this.requiereAyuno = requiereAyuno;
    }
}
