package com.duoc.pixelmeet.api.model;

/** Motivos por los que un usuario puede reportar un comentario. */
public enum MotivoReporte {
    OFENSIVO("Lenguaje ofensivo o insultos"),
    ODIO_O_ACOSO("Odio, amenazas o acoso"),
    ILEGAL("Contenido ilegal (drogas, armas, piratería, estafas)"),
    SPAM("Spam o publicidad");

    private final String etiqueta;

    MotivoReporte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
