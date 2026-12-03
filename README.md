# ms-recepcao — Pacientes e Recepção

Microsserviço responsável por **cadastro/consulta de pacientes e operações de recepção**. É o primeiro dos dois serviços do módulo Recepção e Agendamento. Não mantém tabelas de agendamento: check-in e fila são encaminhados por HTTP ao `ms-agendamentos`.

## Tecnologia e execução

- Spring Boot 4.2.0; Spring Cloud 2026.0.0.
- Java 25 (`maven.compiler.release=25`).
- PostgreSQL, schema próprio `recepcao`.
- Eureka Client; nome de serviço `ms-recepcao`; porta padrão `8082`.
- JWT HS256 como Resource Server.

Configure `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `EUREKA_URL`, `AGENDAMENTOS_URL` e `AUDITORIA_URL`. O schema é criado por `schema.sql`; o Hibernate atualiza as tabelas. O serviço requer PostgreSQL e servidor Eureka disponíveis.

Execute no Linux/macOS:

```bash
./mvnw spring-boot:run
./mvnw test
```

No Windows:

```bat
mvnw.cmd spring-boot:run
mvnw.cmd test
```

No IntelliJ, importe como projeto Maven, selecione JDK 25 em Project SDK e Maven Runner e use **Reload All Maven Projects** depois de abrir o ZIP.

## Responsabilidades e rotas

| Método | Caminho | Acesso | Função |
|---|---|---|---|
| POST | `/api/pacientes` | ADMINISTRADOR, ATENDENTE | Cadastrar paciente |
| GET | `/api/pacientes?ativo=true&busca=...` | ADMINISTRADOR, ATENDENTE, COLABORADOR/MEDICO | Listar pacientes |
| GET | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE, COLABORADOR/MEDICO | Consultar paciente |
| PUT | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE | Atualizar paciente |
| DELETE | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE | Inativar paciente |
| PATCH | `/api/pacientes/{id}/reativar` | ADMINISTRADOR, ATENDENTE | Reativar paciente |
| PATCH | `/api/recepcao/{id}/check-in` | ADMINISTRADOR, ATENDENTE | Registrar chegada no serviço de Agendamentos |
| GET | `/api/recepcao/fila?dia=AAAA-MM-DD` | ADMINISTRADOR, ATENDENTE, COLABORADOR/MEDICO | Consultar fila do dia |

## Segurança: compatibilidade com o monólito

O Resource Server lê a claim JWT `perfis` e preserva as autoridades recebidas, por exemplo `ROLE_ADMINISTRADOR`, `ROLE_ATENDENTE` e `ROLE_COLABORADOR`. Isso corresponde ao `TokenService` e ao `JwtAuthenticationConverter` do monólito fornecido. A chave HS256 deve ser a mesma utilizada pelo serviço de Identidade e Acesso.

O JWT original tem `sub` e `perfis`, mas não inclui o ID do colaborador. Para a regra de agenda/fila própria, o emissor do JWT deve incluir `idColaborador` (ou `idUsuario`) nos tokens de profissionais. Sem essa claim o acesso é recusado, em vez de expor a agenda de todos.

## Integrações

- `ms-agendamentos`: `PATCH /internal/agendamentos/{id}/check-in` e `GET /internal/agendamentos/fila`. O token JWT recebido é encaminhado.
- `ms-auditoria`: eventos de `CRIACAO`, `ATUALIZACAO`, `INATIVACAO` e `REATIVACAO` de paciente são enviados a `AUDITORIA_URL` + `AUDITORIA_EVENTS_PATH`.

**Contrato externo a confirmar com Pedro:** o monólito contém auditoria interna, não contém API HTTP do microsserviço de auditoria. O payload enviado é `{servico, acao, entidade, idEntidade, descricao, dataHora}`; alinhar nomes/caminho com o contrato real do `ms-auditoria`. Falha no envio é registrada em log e não desfaz o cadastro.

## Banco e propriedade dos dados

A tabela `recepcao.pacientes` pertence exclusivamente a este serviço. `ms-agendamentos` não tem entidade JPA `Paciente`, não usa relacionamento ou FK para esta tabela.

## Integração com o API Gateway

Configure o gateway para encaminhar `/api/pacientes/**` e `/api/recepcao/**` para `lb://MS-RECEPCAO`. O gateway é um projeto separado e não está dentro deste ZIP.

## Migração do monólito

A criação do novo schema não copia automaticamente os pacientes que já estão no schema legado. Antes de desligar o monólito, faça a migração dos pacientes para `recepcao.pacientes`, preservando `id_paciente` e CPF. O ID precisa permanecer igual porque os novos agendamentos guardam esse ID como referência externa. Faça backup e valide a contagem/CPFs antes de liberar o tráfego.
