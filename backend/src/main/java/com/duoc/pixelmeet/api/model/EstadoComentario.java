package com.duoc.pixelmeet.api.model;

/**
 * Estado de moderacion de un comentario.
 * <ul>
 *   <li>PUBLICADO: visible para todos.</li>
 *   <li>EN_REVISION: oculto hasta que un ADMIN lo revise; solo su autor lo ve, marcado "en revision".
 *       Llega aqui si el filtro automatico detecta lenguaje ofensivo o ilegal, o si acumula reportes.</li>
 *   <li>RECHAZADO: un ADMIN lo rechazo; no se muestra a nadie.</li>
 * </ul>
 */
public enum EstadoComentario {
    PUBLICADO,
    EN_REVISION,
    RECHAZADO
}
