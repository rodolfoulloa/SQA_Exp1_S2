package com.duoc.pixelmeet.api.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** [Solo ADMIN] Peticiones y respuestas del panel de moderacion de comentarios. */
public final class ModeracionDtos {

    private ModeracionDtos() {
    }

    /** Motivo opcional de la decision del administrador (queda registrado en el comentario). */
    public record DecisionRequest(
            @Size(max = 200, message = "El motivo no puede superar 200 caracteres")
            String motivo) {
    }

    /** Comentario visto desde el panel de moderacion, con sus reportes y la decision tomada. */
    public record ComentarioModeracionDto(Long id, Long eventoId, String evento, String autor, String autorCuenta,
                                          String texto, LocalDateTime creadoEn, String estado,
                                          String motivoRevision, long reportes, List<String> motivosReporte,
                                          String moderadoPor, LocalDateTime moderadoEn, String motivoModeracion) {
    }

    /** Comentarios de un estado, mas el total de cada estado para las pestanas del panel. */
    public record PanelModeracionDto(String estado, Map<String, Long> totales,
                                     List<ComentarioModeracionDto> comentarios) {
    }
}
