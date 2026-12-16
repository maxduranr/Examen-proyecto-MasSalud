-- ============================================================================
-- Script de Base de Datos: Centro Médico MasSalud (MySQL 8+)
-- Diseño normalizado en 3FN (Relación 1:N Paciente -> AtencionMedica
-- y jerarquía Supertipo/Subtipo para las 3 clases derivadas)
-- ============================================================================

DROP DATABASE IF EXISTS massalud_db;
CREATE DATABASE massalud_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE massalud_db;

-- 1. Entidad relacionada: Paciente (C4)
CREATE TABLE paciente (
                          rut VARCHAR(12) NOT NULL,
                          nombre_completo VARCHAR(120) NOT NULL,
                          telefono CHAR(9) NOT NULL,
                          prevision ENUM('FONASA', 'ISAPRE', 'PARTICULAR') NOT NULL,
                          CONSTRAINT pk_paciente PRIMARY KEY (rut)
);

-- 2. Supertipo: AtencionMedica (C1, C5, C6)
CREATE TABLE atencion_medica (
                                 codigo_atencion VARCHAR(10) NOT NULL,
                                 tipo_atencion ENUM('CONSULTA_MEDICA', 'EXAMEN_CLINICO', 'PROCEDIMIENTO_AMBULATORIO') NOT NULL,
                                 fecha_hora DATETIME NOT NULL,
                                 duracion_base_minutos INT NOT NULL,
                                 nombre_profesional VARCHAR(120) NOT NULL,
                                 motivo_consulta VARCHAR(255) NOT NULL,
                                 estado ENUM('AGENDADA', 'EN_ESPERA', 'EN_ATENCION', 'FINALIZADA') NOT NULL DEFAULT 'AGENDADA',
                                 paciente_rut VARCHAR(12) NOT NULL,
                                 CONSTRAINT pk_atencion_medica PRIMARY KEY (codigo_atencion),
                                 CONSTRAINT fk_atencion_paciente
                                     FOREIGN KEY (paciente_rut) REFERENCES paciente(rut)
                                         ON UPDATE CASCADE
                                         ON DELETE RESTRICT,
                                 CONSTRAINT chk_duracion_base
                                     CHECK (duracion_base_minutos BETWEEN 15 AND 180)
);

-- 3. Subtipo 1: ConsultaMedica (C1)
CREATE TABLE consulta_medica (
                                 codigo_atencion VARCHAR(10) NOT NULL,
                                 especialidad ENUM('MEDICINA_GENERAL', 'PEDIATRIA', 'GERIATRIA') NOT NULL,
                                 modalidad ENUM('PRESENCIAL', 'TELEMEDICINA') NOT NULL,
                                 CONSTRAINT pk_consulta_medica PRIMARY KEY (codigo_atencion),
                                 CONSTRAINT fk_consulta_atencion
                                     FOREIGN KEY (codigo_atencion) REFERENCES atencion_medica(codigo_atencion)
                                         ON UPDATE CASCADE
                                         ON DELETE CASCADE
);

-- 4. Subtipo 2: ExamenClinico (C1)
CREATE TABLE examen_clinico (
                                codigo_atencion VARCHAR(10) NOT NULL,
                                categoria ENUM('LABORATORIO_SANGRE', 'IMAGENOLOGIA', 'CARDIOLOGIA') NOT NULL,
                                requiere_ayuno BOOLEAN NOT NULL DEFAULT FALSE,
                                CONSTRAINT pk_examen_clinico PRIMARY KEY (codigo_atencion),
                                CONSTRAINT fk_examen_atencion
                                    FOREIGN KEY (codigo_atencion) REFERENCES atencion_medica(codigo_atencion)
                                        ON UPDATE CASCADE
                                        ON DELETE CASCADE
);

-- 5. Subtipo 3: ProcedimientoAmbulatorio (C1)
CREATE TABLE procedimiento_ambulatorio (
                                           codigo_atencion VARCHAR(10) NOT NULL,
                                           complejidad ENUM('BAJA', 'MEDIA') NOT NULL,
                                           cantidad_insumos INT NOT NULL,
                                           CONSTRAINT pk_procedimiento_ambulatorio PRIMARY KEY (codigo_atencion),
                                           CONSTRAINT fk_procedimiento_atencion
                                               FOREIGN KEY (codigo_atencion) REFERENCES atencion_medica(codigo_atencion)
                                                   ON UPDATE CASCADE
                                                   ON DELETE CASCADE,
                                           CONSTRAINT chk_cantidad_insumos
                                               CHECK (cantidad_insumos BETWEEN 1 AND 20)
);

-- ============================================================================
-- Datos ficticios iniciales de prueba (C8)
-- ============================================================================
INSERT INTO paciente (rut, nombre_completo, telefono, prevision) VALUES
                                                                     ('12345678-5', 'Camila Rojas Soto', '912345678', 'FONASA'),
                                                                     ('18456789-K', 'Matías Fuentes Díaz', '987654321', 'ISAPRE'),
                                                                     ('15987654-3', 'Elena Paredes Vega', '955443322', 'PARTICULAR');

-- Ejemplo 1: Consulta Médica
INSERT INTO atencion_medica (
    codigo_atencion, tipo_atencion, fecha_hora, duracion_base_minutos,
    nombre_profesional, motivo_consulta, estado, paciente_rut
) VALUES (
             'CON-1024', 'CONSULTA_MEDICA', '2026-12-11 09:30:00', 30,
             'Dra. Valentina Morales', 'Control pediátrico anual', 'AGENDADA', '12345678-5'
         );
INSERT INTO consulta_medica (codigo_atencion, especialidad, modalidad)
VALUES ('CON-1024', 'PEDIATRIA', 'PRESENCIAL');

-- Ejemplo 2: Examen Clínico
INSERT INTO atencion_medica (
    codigo_atencion, tipo_atencion, fecha_hora, duracion_base_minutos,
    nombre_profesional, motivo_consulta, estado, paciente_rut
) VALUES (
             'EXA-0482', 'EXAMEN_CLINICO', '2026-12-11 10:15:00', 20,
             'TM. Rodrigo Silva', 'Perfil lipídico y glicemia', 'EN_ESPERA', '18456789-K'
         );
INSERT INTO examen_clinico (codigo_atencion, categoria, requiere_ayuno)
VALUES ('EXA-0482', 'LABORATORIO_SANGRE', TRUE);

-- Ejemplo 3: Procedimiento Ambulatorio
INSERT INTO atencion_medica (
    codigo_atencion, tipo_atencion, fecha_hora, duracion_base_minutos,
    nombre_profesional, motivo_consulta, estado, paciente_rut
) VALUES (
             'PRO-3015', 'PROCEDIMIENTO_AMBULATORIO', '2026-12-11 11:00:00', 45,
             'Enf. Carolina Herrera', 'Curación avanzada postoperatoria', 'AGENDADA', '15987654-3'
         );
INSERT INTO procedimiento_ambulatorio (codigo_atencion, complejidad, cantidad_insumos)
VALUES ('PRO-3015', 'MEDIA', 4);