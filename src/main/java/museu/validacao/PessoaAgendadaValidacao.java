package museu.validacao;

import museu.modelo.TipoIngresso;

public class PessoaAgendadaValidacao {

    public static boolean nomeValido(String nome) {
        if (nome == null) {
            return false;
        }

        String nomeTratado = nome.strip();
        return !nomeTratado.isBlank() && nomeTratado.length() <= 120;
    }

    public static String normalizarCpf(String cpf) {
        if (cpf == null) {
            return null;
        }

        String entrada = cpf.strip();

        if (entrada.matches("[0-9]{11}")) {
            return entrada;
        }

        if (entrada.matches("[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")) {
            return entrada.replace(".", "").replace("-", "");
        }

        return null;
    }

    public static boolean cpfValido(String cpf) {
        String numeros = normalizarCpf(cpf);

        if (numeros == null) {
            return false;
        }

        if (numeros.equals(numeros.substring(0, 1).repeat(11))) {
            return false;
        }

        int primeiroDigito = calcularDigito(numeros, 9);
        int segundoDigito = calcularDigito(numeros, 10);

        return primeiroDigito == numeros.charAt(9) - '0'
                && segundoDigito == numeros.charAt(10) - '0';
    }

    private static int calcularDigito(String numeros, int quantidade) {
        int soma = 0;
        int peso = quantidade + 1;

        for (int i = 0; i < quantidade; i++) {
            int digito = numeros.charAt(i) - '0';
            soma += digito * peso;
            peso--;
        }

        int resultado = 11 - (soma % 11);
        return resultado >= 10 ? 0 : resultado;
    }

    public static boolean tipoIngressoValido(TipoIngresso tipoIngresso) {
        return tipoIngresso != null;
    }
    
}//class PessoaAgendadaValidacao.