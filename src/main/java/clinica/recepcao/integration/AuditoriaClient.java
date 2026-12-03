package clinica.recepcao.integration;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Slf4j
public class AuditoriaClient {

    private final RestClient client;
    private final String endpoint;

    public AuditoriaClient(RestClient.Builder builder,
            @Value("${integrations.auditoria.url:http://ms-auditoria}") String baseUrl,
            @Value("${integrations.auditoria.events-path:/api/auditoria/eventos}") String path) {
        this.client = builder.build();
        this.endpoint = baseUrl.replaceAll("/$", "") + path;
    }

    public void registrar(String acao, Long idPaciente, String descricao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("servico", "ms-recepcao");
        dados.put("acao", acao);
        dados.put("entidade", "PACIENTE");
        dados.put("idEntidade", idPaciente);
        dados.put("descricao", descricao);
        dados.put("dataHora", Instant.now().toString());

        try {
            var request = client.post().uri(endpoint).body(dados);
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
                request.header("Authorization", "Bearer " + jwt.getTokenValue());
            }
            request.retrieve().toBodilessEntity();
        } catch (Exception exception) {
            // A auditoria não deve apagar uma alteração válida no cadastro de paciente.
            log.warn("Não foi possível enviar o evento {} ao serviço de auditoria: {}", acao, exception.getMessage());
        }
    }
}
