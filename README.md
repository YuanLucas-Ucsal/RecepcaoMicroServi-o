# ms-recepcao — Pacientes e Recepção

Microsserviço responsável por **cadastro/consulta de pacientes e operações de recepção**. Check-in e fila são encaminhados por HTTP ao `ms-agendamentos`; não mantém tabelas de agendamento.

## Tecnologia e execução

- Spring Boot 4.2.0; Spring Cloud 2026.0.0.
- Java 21 (`maven.compiler.release=21`).
- PostgreSQL, schema próprio `recepcao`.
- Eureka Client; nome padrão `paciente`; porta padrão **8087**.
- JWT HS256 como Resource Server.

Variáveis obrigatórias/relevantes: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `EUREKA_URL`, `AGENDAMENTOS_URL`, `AUDITORIA_URL` e `INTERNAL_API_KEY`. Não existe chave JWT padrão. A aplicação falha ao iniciar sem `JWT_SECRET` ou se a chave tiver menos de 32 bytes. Use exatamente a chave configurada no serviço Identidade e Acesso.

O arquivo `.env.example` lista as variáveis. O Spring Boot não carrega `.env` automaticamente: configure-as na configuração de execução do IntelliJ ou no ambiente do processo.

Windows:

```bat
mvnw.cmd clean test
mvnw.cmd spring-boot:run
```

## Rotas

| Método | Caminho | Acesso | Função |
|---|---|---|---|
| POST | `/api/pacientes` | ADMINISTRADOR, ATENDENTE | Cadastrar paciente |
| GET | `/api/pacientes?ativo=true&busca=...` | ADMINISTRADOR, ATENDENTE, COLABORADOR | Listar pacientes |
| GET | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE, COLABORADOR | Consultar paciente |
| GET | `/api/pacientes/{id}/referencia-agendamento` | ADMINISTRADOR, ATENDENTE | Retornar ID, nome e status para Agendamento |
| PUT | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE | Atualizar paciente |
| DELETE | `/api/pacientes/{id}` | ADMINISTRADOR, ATENDENTE | Inativar paciente |
| PATCH | `/api/pacientes/{id}/reativar` | ADMINISTRADOR, ATENDENTE | Reativar paciente |
| PATCH | `/api/recepcao/{id}/check-in` | ADMINISTRADOR, ATENDENTE | Registrar chegada no ms-agendamentos |
| GET | `/api/recepcao/fila?dia=AAAA-MM-DD` | ADMINISTRADOR, ATENDENTE, COLABORADOR | Consultar fila; colaborador vê apenas a própria |

## Eureka e integração com os demais serviços

O serviço registra no Eureka como `paciente` por padrão, conforme o Client do Daniel. Agendamento registra como `agendamento`. Remova valores antigos das variáveis de ambiente e configure o Gateway para `lb://paciente` e `lb://agendamento`. As pastas e artefatos Maven mantêm os nomes anteriores. A porta pode ser alterada por `SERVER_PORT`, mas o padrão para o ambiente do grupo é 8087.

`ms-agendamentos` chama `GET /api/pacientes/{id}/referencia-agendamento` para validar se o paciente existe e está ativo e obter o nome que será copiado no agendamento.

## Segurança e ID do colaborador

O Resource Server lê a claim `perfis`, que contém as autoridades emitidas pelo sistema de Identidade e Acesso, como `ROLE_ADMINISTRADOR`, `ROLE_ATENDENTE` e `ROLE_COLABORADOR`. A fila de colaborador usa `idUsuario` como identificador principal do JWT e aceita `idColaborador` somente como compatibilidade com tokens antigos.

O JWT do monólito anexado possui `sub` e `perfis`, mas não possui `idUsuario`. A claim `nome` não substitui um ID único. Portanto, o serviço de Identidade e Acesso/Marco precisa incluir `idUsuario` nos tokens de usuários com perfil `ROLE_COLABORADOR`; enquanto essa alteração não existir, o colaborador receberá 403 na fila. Este microsserviço não emite tokens.

## Auditoria — contrato do Pedro

Os eventos de cadastro, edição, inativação e reativação são enviados após commit para o serviço `auditoria-relatorios`, em `POST /api/internal/logs`, com o header `X-Internal-Key`. O corpo usa `servicoOrigem` (e não `servico`) e não inclui `dataHora`:

```json
{
  "servicoOrigem": "paciente",
  "acao": "CRIACAO",
  "entidade": "PACIENTE",
  "idEntidade": 12,
  "descricao": "Paciente criado",
  "idUsuario": 42,
  "nomeUsuario": "Usuario de teste",
  "cpfUsuario": "12345678901"
}
```

Configure `AUDITORIA_URL=http://auditoria-relatorios` e `INTERNAL_API_KEY` com a chave compartilhada pelo Pedro. O campo servicoOrigem segue spring.application.name. O check-in é auditado pelo serviço agendamento, que persiste a operação. Sem essa chave, o evento não é enviado e um erro explícito é registrado no log; a operação de paciente não é revertida por falha de auditoria.

## Erros HTTP

As respostas seguem o formato consumido pelo frontend: `timestamp`, `status`, `mensagem` e `campos`. Erros de validação preenchem `campos` com o nome do atributo e sua mensagem; CPF duplicado retorna uma mensagem compreensível. Conflitos de integridade/concorrência retornam 409.

## Banco e migração

A tabela `recepcao.pacientes` pertence exclusivamente a este serviço. Agendamentos armazena apenas `idPaciente` e `nomePaciente`, sem entidade JPA, relacionamento ou chave estrangeira para esta tabela. Antes de desligar o monólito, migre os pacientes preservando seus IDs e CPFs; não há cópia automática do banco legado.

## Revisão adicional de integração

Os clientes HTTP recebem explicitamente o builder `@LoadBalanced` para descoberta via Eureka. IDs inválidos no JWT são rejeitados com HTTP 403. As variáveis de ambiente antigas podem sobrescrever os novos padrões: revise as configurações do IntelliJ/Gateway.
Erros de negócio retornados pelo agendamento em check-in/fila preservam o status e a mensagem quando seguem o contrato `mensagem`/`campos`.

## Padronização de auditoria com Estrutura Administrativa

- Configure `INTERNAL_API_KEY` com a chave real fornecida pelo Pedro, igual à do receptor `auditoria-relatorios`. `AUDITORIA_INTERNAL_KEY` continua como alternativa quando a variável principal não estiver definida. Não existe chave interna padrão.
- Os campos de autoria são extraídos do JWT autenticado no momento da operação: `idUsuario` (prioritário), com `usuarioId` como alternativa **apenas para a auditoria**; `nome`/`nomeUsuario`; `cpfUsuario`/`cpf` ou `sub` quando contém CPF no formato esperado. Campos indisponíveis são enviados como nulos; não se inventa CPF ou ID.
- A autorização de agenda e fila continua exigindo a identificação do colaborador pelo contrato anterior (`idUsuario`, ou `idColaborador` legado). Não se assume que `usuarioId` do administrativo pertença ao mesmo espaço de IDs dos colaboradores. O Marco precisa confirmar essa correspondência e emitir `idUsuario` corretamente.
- O autor é capturado antes do commit, e o evento é enviado depois da confirmação da transação. O check-in é registrado apenas pelo serviço que persiste a operação.
- O ZIP do Pedro contém o cliente de Estrutura Administrativa, não o receptor `auditoria-relatorios`. Não é possível confirmar obrigatoriedade dos campos, enum do receptor ou entrega efetiva sem esse código e teste integrado. Falhas de envio são registradas; não há fila persistente de reenvio.
