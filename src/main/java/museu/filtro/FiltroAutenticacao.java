package museu.filtro;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import museu.bean.LoginBean;
import museu.dto.UsuarioAutenticado;
import museu.modelo.PerfilUsuario;

@WebFilter("/admin/*")
public class FiltroAutenticacao implements Filter {

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		HttpServletRequest requisicao = (HttpServletRequest) request;
		HttpServletResponse resposta = (HttpServletResponse) response;

		resposta.setHeader("Cache-Control", "no-store");

		HttpSession sessao = requisicao.getSession(false);

		if (sessao == null
				|| !(sessao.getAttribute(LoginBean.USUARIO_NA_SESSAO) instanceof UsuarioAutenticado usuario)) {
			redirecionarParaLogin(requisicao, resposta);
			return;
		}

		boolean paginaCadastroFuncionario = "/admin/cadastro-funcionario.xhtml".equals(requisicao.getServletPath());

		if (paginaCadastroFuncionario && usuario.perfil() != PerfilUsuario.ADMIN) {
			resposta.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		chain.doFilter(request, response);
	}

	private void redirecionarParaLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {

		String login = request.getContextPath() + "/login.xhtml";
		boolean requisicaoAjax = "partial/ajax".equals(request.getHeader("Faces-Request"));

		if (!requisicaoAjax) {
			response.sendRedirect(login);
			return;
		}

		response.setContentType("text/xml");
		response.setCharacterEncoding("UTF-8");
		response.getWriter().printf("<partial-response><redirect url=\"%s\"/></partial-response>", login);
	}

}// class FiltroAutenticacao.