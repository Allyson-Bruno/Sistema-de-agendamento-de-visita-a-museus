package museu.dto;

import java.io.Serializable;

import museu.modelo.PerfilUsuario;

public record UsuarioAutenticado(
        Long usuarioId,
        PerfilUsuario perfil,
        Long museuId) implements Serializable {
	
	public boolean podeAcessarMuseu(Long museuSolicitadoId) {
	    if (usuarioId == null || museuSolicitadoId == null) {
	        return false;
	    }

	    if (perfil == PerfilUsuario.ADMIN) {
	        return true;
	    }

	    return perfil == PerfilUsuario.FUNCIONARIO
	            && museuSolicitadoId.equals(museuId);
	}

}//record UsuarioAutenticado.