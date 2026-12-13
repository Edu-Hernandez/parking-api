-- =====================================================
-- V14: Plano gráfico de estacionamiento (1:1 con parkings)
-- Guarda la geometría (LayoutDocument JSON) sin mezclarla
-- con las consultas paginadas de parkings ni con el estado
-- operativo de las plazas.
-- =====================================================

CREATE TABLE parking_layouts (
    parking_id UUID PRIMARY KEY REFERENCES parkings(id) ON DELETE CASCADE,
    schema_version INTEGER NOT NULL DEFAULT 1,
    layout JSONB NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
