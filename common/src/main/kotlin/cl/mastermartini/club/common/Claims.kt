package cl.mastermartini.club.common

data class Claims(val usuarioId: Long, val rol: Rol, val negocioId: Long?, val verificado: Boolean)
