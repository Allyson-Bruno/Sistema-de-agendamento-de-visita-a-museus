# Sistema-de-agendamento-de-visita-a-museus
Segundo trabalho para a disciplina de Programação Web do 4° Período do curso técnico em informática do IF Sudeste MG Campus Barbacena.

# VisitaMuseu

Sistema de agendamento de visitas ao Museu Municipal de Barbacena e ao Museu da Loucura, desenvolvido para a disciplina de Programação Web do curso Técnico em Informática do IF Sudeste MG — Campus Barbacena.

![Tela “Conheça os museus de Barbacena”, com o Museu Municipal de Barbacena e o Museu da Loucura lado a lado](docs/imagens/museus-de-barbacena.jpeg)

## Funcionalidades

- Consultar os horários e as vagas disponíveis em cada museu.
- Agendar visitas em grupo e gerar um comprovante com código de confirmação.
- Cancelar a participação de um visitante ou a reserva do grupo.
- Registrar o comparecimento dos visitantes e gerar o relatório diário por museu.
- Consultar museus e agendamentos pelas APIs REST e GraphQL.

## Tecnologias

| Componente | Tecnologias |
|---|---|
| Aplicação web | Java 18, JSF 2.3 e Bootstrap |
| Persistência | JPA, Hibernate e PostgreSQL |
| APIs | JAX-RS com Jersey e GraphQL Java |
| Build e servidor | Maven e Apache Tomcat 9 |
| Testes | JUnit |

## Como executar

### 1. Preparar o banco de dados

No PostgreSQL, crie o banco `visita_museu`:

```sql
CREATE DATABASE visita_museu;
```

Conecte-se ao banco criado e execute o arquivo [`scriptsql/museu.sql`](scriptsql/museu.sql). Execute esse script uma única vez em um banco vazio. Ele cria as tabelas e cadastra os dois museus, seus horários de visita e o usuário administrativo `all`.

### 2. Configurar a conexão

A aplicação usa o PostgreSQL em `localhost:5432`. Configure as variáveis de ambiente abaixo para o processo que inicia o Tomcat:

| Variável | Valor |
|---|---|
| `MUSEU_DB_USER` | Usuário do PostgreSQL com acesso ao banco `visita_museu` |
| `MUSEU_DB_PASSWORD` | Senha desse usuário do PostgreSQL |

Se configurar as variáveis pelo Windows, reabra o Eclipse para que ele reconheça os novos valores.

### 3. Iniciar pelo Eclipse

1. Importe a pasta do projeto em **File → Import → Maven → Existing Maven Projects**.
2. Configure o projeto com o **JDK 18**.
3. Clique com o botão direito no projeto e selecione **Run As → Run on Server**.
4. Selecione o **Apache Tomcat 9** e inicie o servidor.

### 4. Verificar a execução

| Endereço | Resultado esperado |
|---|---|
| `http://localhost:8080/VisitaMuseu/index.xhtml` | Página inicial do sistema |
| `http://localhost:8080/VisitaMuseu/api/museus` | Lista em JSON com o Museu Municipal de Barbacena e o Museu da Loucura |

## REST e GraphQL no VisitaMuseu

A API REST oferece rotas para consultar museus e agendamentos e cancelar reservas. Por exemplo, `GET /api/museus/1` consulta o Museu Municipal de Barbacena, e `DELETE /api/agendamentos/{codigoConfirmacao}` cancela uma reserva pelo código do comprovante.

O GraphQL foi utilizado para consultar dados relacionados em uma única requisição e permitir que o cliente escolha os campos da resposta. No VisitaMuseu, isso é útil para montar um painel com o nome de cada museu e as reservas de um determinado dia.

| Para montar o painel dos dois museus | Requisições necessárias |
|---|---|
| REST | Uma chamada a `GET /api/museus` para obter os IDs e uma chamada a `GET /api/agendamentos?museu={id}&data=2026-12-15` para cada museu. Total de três requisições HTTP. |
| GraphQL | Uma chamada a `/api/graphql` com a consulta abaixo. O cliente recebe o nome de cada museu e, para cada reserva, o horário e a quantidade de pessoas. |

```graphql
{
  museus {
    nome
    agendamentos(data: "2026-12-15") {
      horario
      quantidadePessoas
    }
  }
}
```

Se o painel precisar exibir apenas os nomes dos museus, basta solicitar `{ museus { nome } }` no mesmo endpoint.

# Roteiro de testes REST e GraphQL

Parte 3 do segundo trabalho.

## API REST e cancelamento

As consultas usam o método `GET` e podem ser abertas diretamente no navegador com o VisitaMuseu em execução no Tomcat. 

Os IDs e horários dos museus correspondem ao cadastro de demonstração. Ajuste as datas conforme as reservas existentes. Substitua `{codigoConfirmacao}` pelo UUID de um comprovante ativo, sem as chaves. Nos testes de registro inexistente, use um identificador ausente do banco.

### 1. Listar os museus cadastrados

**URL:** `http://localhost:8080/VisitaMuseu/api/museus`

**Resultado esperado:** `200 OK` · `Content-Type: application/json`

```json
[
  {
    "id": 1,
    "nome": "Museu Municipal de Barbacena",
    "capacidadePorHorario": 5
  },
  {
    "id": 2,
    "nome": "Museu da Loucura",
    "capacidadePorHorario": 10
  }
]
```

### 2. Consultar um museu pelo ID

**URL:** `http://localhost:8080/VisitaMuseu/api/museus/1`

**Resultado esperado:** `200 OK`, com um objeto JSON contendo os dados do museu de ID `1`.

```json
{
  "id": 1,
  "nome": "Museu Municipal de Barbacena",
  "capacidadePorHorario": 5
}
```

### 3. Consultar um ID inexistente

**URL:** `http://localhost:8080/VisitaMuseu/api/museus/999999`

**Resultado esperado:** `404 Not Found`, com a seguinte mensagem em JSON:

```json
{
  "mensagem": "Museu não encontrado."
}
```

**Variação com ID inválido.** `GET http://localhost:8080/VisitaMuseu/api/museus/abc` deve retornar `400 Bad Request` e `{"mensagem":"O ID do museu deve ser numérico."}`.

### 4. Consulta de agendamentos por museu e data

**Método:** `GET`

| Cenário | URL de exemplo | Resultado esperado |
|---|---|---|
| Museu e dia com reserva conhecida | `http://localhost:8080/VisitaMuseu/api/agendamentos?museu=1&data=2026-12-15` | `200`, com uma entrada por reserva e a quantidade correta de pessoas |
| Museu e dia sem reservas | `http://localhost:8080/VisitaMuseu/api/agendamentos?museu=1&data=2026-12-31` (escolha um dia sem reservas) | `200` e `[]` |
| Data em formato inválido | `http://localhost:8080/VisitaMuseu/api/agendamentos?museu=1&data=15-12-2026` | `400`, com mensagem em JSON |
| Data ausente | `http://localhost:8080/VisitaMuseu/api/agendamentos?museu=1` | `400`, com mensagem solicitando os filtros |

### 5. Consulta de agendamento pelo código de confirmação

**Método:** `GET`  
**Endpoint:** `/api/agendamentos/{codigoConfirmacao}`

| Cenário | URL | Resultado esperado |
|---|---|---|
| Reserva ativa | `http://localhost:8080/VisitaMuseu/api/agendamentos/{codigoConfirmacao}` | `200 OK` e um objeto com o código, museu, data, horário, quantidade de pessoas e participantes. |
| Código válido sem reserva correspondente | `http://localhost:8080/VisitaMuseu/api/agendamentos/00000000-0000-0000-0000-000000000000` | `404` e `{"mensagem":"Agendamento não encontrado."}`. |
| Código com formato inválido | `http://localhost:8080/VisitaMuseu/api/agendamentos/abc` | `400` e `{"mensagem":"Código de confirmação inválido."}`. |

### 6. Consulta das pessoas de um agendamento

**Método:** `GET`  
**Endpoint:** `/api/agendamentos/{codigoConfirmacao}/pessoas`

Para testar uma reserva ativa, substitua `{codigoConfirmacao}` pelo UUID do comprovante, sem as chaves.

| Cenário | URL | Resultado esperado |
|---|---|---|
| Participantes de uma reserva ativa | `http://localhost:8080/VisitaMuseu/api/agendamentos/{codigoConfirmacao}/pessoas` | `200 OK` e uma lista JSON. Cada participante contém apenas `nome` e `tipoIngresso`. |
| Código sem reserva correspondente | `http://localhost:8080/VisitaMuseu/api/agendamentos/00000000-0000-0000-0000-000000000000/pessoas` | `404` e `{"mensagem":"Agendamento não encontrado."}`. |
| Código com formato inválido | `http://localhost:8080/VisitaMuseu/api/agendamentos/abc/pessoas` | `400` e `{"mensagem":"Código de confirmação inválido."}`. |

### 7. Cancelamento de grupo na camada de serviço

| Cenário | Operação | Resultado esperado |
|---|---|---|
| Cancelar reserva de duas pessoas pelo código | `cancelarGrupo(codigo)` | A reserva e as duas participações são removidas. |
| Repetir o cancelamento | `cancelarGrupo(codigo)` com o mesmo código | O serviço informa `RESERVA_NAO_ENCONTRADA`. |
| Omitir o e-mail no fluxo do JSF | `cancelarGrupo(codigo, email)` com e-mail nulo ou em branco | O serviço rejeita o cancelamento e preserva a reserva com as duas pessoas. |

### 8. Rota de cancelamento de agendamento

**Método:** `DELETE`  
**Endpoint:** `/api/agendamentos/{codigoConfirmacao}`

| Cenário | URL | Resultado esperado |
|---|---|---|
| Código com formato inválido | `http://localhost:8080/VisitaMuseu/api/agendamentos/abc` | `400 Bad Request` e `{"mensagem":"Código de confirmação inválido."}`. |
| UUID sem reserva correspondente | `http://localhost:8080/VisitaMuseu/api/agendamentos/00000000-0000-0000-0000-000000000000` | `404 Not Found` e `{"mensagem":"Agendamento não encontrado."}`. |

### 9. Cancelamento de uma reserva e liberação de vagas

Na tela de agendamento, confira as vagas antes e depois do cancelamento para o mesmo museu, data e horário. Ao cancelar um grupo de duas pessoas, a disponibilidade deve aumentar em duas vagas.

**Base da API:** `http://localhost:8080/VisitaMuseu/api`

| Cenário | Método e caminho | Resultado esperado |
|---|---|---|
| Consultar a reserva antes do cancelamento | `GET /agendamentos/{codigoConfirmacao}` | `200` e `quantidadePessoas` igual a `2`. |
| Cancelar o grupo | `DELETE /agendamentos/{codigoConfirmacao}` | `200` e `{"mensagem":"Agendamento cancelado."}`. |
| Consultar o código cancelado | `GET /agendamentos/{codigoConfirmacao}` | `404` e `{"mensagem":"Agendamento não encontrado."}`. |
| Listar as reservas do museu na data | `GET /agendamentos?museu={id}&data={AAAA-MM-DD}` | `200` e lista sem a reserva cancelada. |
| Repetir o cancelamento | `DELETE /agendamentos/{codigoConfirmacao}` | `404`. A disponibilidade permanece igual à registrada após o primeiro cancelamento. |

### 10. Execução do DELETE no PowerShell

| Cenário | Método e rota | Retorno confirmado |
|---|---|---|
| Cancelar uma reserva ativa | `DELETE /api/agendamentos/{codigoConfirmacao}` | `200 OK` |
| Repetir o cancelamento com o mesmo código | `DELETE /api/agendamentos/{codigoConfirmacao}` | `404 Not Found` |

Para reproduzir com uma reserva de teste, substitua o marcador pelo UUID do comprovante:

```powershell
curl.exe -i -X DELETE "http://localhost:8080/VisitaMuseu/api/agendamentos/{codigoConfirmacao}"
```

## Consultas GraphQL pelo navegador

**Método:** `GET`  
**Endpoint:** `http://localhost:8080/VisitaMuseu/api/graphql`

Com o Tomcat em execução, abra as URLs abaixo no navegador. O parâmetro `query` define quais campos serão retornados. Nos erros de execução GraphQL, confira o campo `errors` no JSON mesmo quando o status HTTP for `200`.

### 1. Query 1: Museus com agendamentos

#### Seleção dos campos de museu

##### Teste 1. Consultar apenas os nomes

```graphql
{ museus { nome } }
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%7D%7D
```

**Resultado esperado:** a lista `data.museus` contém o Museu Municipal de Barbacena e o Museu da Loucura. Cada objeto apresenta apenas o campo `nome`.

##### Teste 2. Consultar nomes e capacidades por horário

```graphql
{ museus { nome capacidadePorHorario } }
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%20capacidadePorHorario%7D%7D
```

**Resultado esperado:** cada museu apresenta `nome` e `capacidadePorHorario`. O Museu Municipal de Barbacena tem capacidade de 5 visitantes por horário, e o Museu da Loucura tem capacidade de 10.

#### Agendamentos filtrados por data

##### Teste 3. Consultar um dia com reserva ativa

```graphql
{
  museus {
    nome
    agendamentos(data: "2026-12-15") {
      horario
      quantidadePessoas
    }
  }
}
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%20agendamentos%28data%3A%222026-12-15%22%29%7Bhorario%20quantidadePessoas%7D%7D%7D
```

**Resultado esperado:** a reserva aparece na lista `agendamentos` do museu correspondente. O `horario` e a `quantidadePessoas` devem coincidir com o comprovante. Se a reserva de teste for de outro dia, substitua `2026-12-15` pela data correta na URL.

##### Teste 4. Consultar um dia sem reservas

```graphql
{
  museus {
    nome
    agendamentos(data: "2026-12-31") {
      horario
      quantidadePessoas
    }
  }
}
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%20agendamentos%28data%3A%222026-12-31%22%29%7Bhorario%20quantidadePessoas%7D%7D%7D
```

**Resultado esperado:** os dois museus aparecem na resposta, cada um com `"agendamentos": []`. A data `2026-12-31` é um exemplo. Para reproduzir o teste, use um dia sem reservas em ambos os museus.

##### Teste 5. Repetir a consulta de nomes sem informar data

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%7D%7D
```

**Resultado esperado:** a resposta continua trazendo apenas os nomes dos dois museus. A data é obrigatória somente quando a consulta solicita o campo `agendamentos`.

#### Primeiro e último horário de visita por museu

##### Teste 6. Consultar os horários dos museus

```graphql
{ museus { nome horarioInicio horarioFim } }
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%20horarioInicio%20horarioFim%7D%7D
```

**Resultado esperado com os horários do cadastro inicial:**

| Museu | `horarioInicio` | `horarioFim` |
|---|---|---|
| Museu Municipal de Barbacena | `08:00` | `18:00` |
| Museu da Loucura | `09:00` | `17:00` |

##### Teste 7. Consultar horários e agendamentos na mesma requisição

```graphql
{
  museus {
    nome
    horarioInicio
    horarioFim
    agendamentos(data: "2026-12-15") {
      horario
      quantidadePessoas
    }
  }
}
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bmuseus%7Bnome%20horarioInicio%20horarioFim%20agendamentos%28data%3A%222026-12-15%22%29%7Bhorario%20quantidadePessoas%7D%7D%7D
```

**Resultado esperado:** cada museu apresenta seu primeiro e último horário de visita e as reservas da data solicitada. Para conferir uma reserva conhecida, substitua `2026-12-15` pela data do comprovante. Um museu sem reservas no dia mantém seus horários cadastrados e retorna `agendamentos: []`.

### 2. Query 2: Detalhes de um agendamento por código

#### Teste 8. Consultar uma reserva ativa

```graphql
{
  agendamento(codigo: "CODIGO_DA_RESERVA") {
    codigoConfirmacao
    museu { nome }
    data
    horario
    quantidadePessoas
    status
    pessoas { nome tipoIngresso }
  }
}
```

Na URL abaixo, substitua somente `CODIGO_DA_RESERVA` pelo UUID de um comprovante ativo.

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bagendamento%28codigo%3A%22CODIGO_DA_RESERVA%22%29%7BcodigoConfirmacao%20museu%7Bnome%7D%20data%20horario%20quantidadePessoas%20status%20pessoas%7Bnome%20tipoIngresso%7D%7D%7D
```

**Resultado esperado:** `data.agendamento` contém o código, o nome do museu, a data, o horário, a quantidade de pessoas, o status `ATIVO` e os participantes. A quantidade deve coincidir com o número de pessoas na lista e com o comprovante.

#### Teste 9. Consultar um UUID sem reserva correspondente

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bagendamento%28codigo%3A%2200000000-0000-0000-0000-000000000000%22%29%7Bstatus%7D%7D
```

**Resultado esperado:** `data.agendamento` é `null` e o campo `errors` contém a mensagem “Agendamento não encontrado.”.

#### Teste 10. Informar um código inválido

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7Bagendamento%28codigo%3A%22abc%22%29%7Bstatus%7D%7D
```

**Resultado esperado:** `data.agendamento` é `null` e o campo `errors` contém a mensagem “Código de confirmação inválido.”.

### 3. Query 3: Resumo diário por museu

#### Teste 11. Museu com reservas na data

```graphql
{
  resumoMuseu(museuId: 1, data: "2026-12-15") {
    totalAgendamentos
    totalPessoas
  }
}
```

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7BresumoMuseu%28museuId%3A1%2Cdata%3A%222026-12-15%22%29%7BtotalAgendamentos%20totalPessoas%7D%7D
```

**Resultado esperado:** `totalAgendamentos` corresponde ao número de reservas do museu na data. `totalPessoas` corresponde à soma dos participantes dessas reservas. Substitua o ID e a data pelos valores que deseja testar (garanta que existam).

#### Teste 12. Museu cadastrado em um dia sem reservas

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7BresumoMuseu%28museuId%3A1%2Cdata%3A%222026-12-31%22%29%7BtotalAgendamentos%20totalPessoas%7D%7D
```

**Resultado esperado**, se não houver reservas nessa data:

```json
{
  "data": {
    "resumoMuseu": {
      "totalAgendamentos": 0,
      "totalPessoas": 0
    }
  }
}
```

#### Teste 13. Museu inexistente

```text
http://localhost:8080/VisitaMuseu/api/graphql?query=%7BresumoMuseu%28museuId%3A999999%2Cdata%3A%222026-12-15%22%29%7BtotalAgendamentos%20totalPessoas%7D%7D
```

**Resultado esperado:** se o ID não existir, `data.resumoMuseu` será `null` e `errors` conterá a mensagem “Museu não encontrado.”.
