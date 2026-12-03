package clinica.recepcao.integration;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import clinica.recepcao.api.AgendamentoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class AgendamentoClient {

    private final RestClient client;
    private final String baseUrl;

    public AgendamentoClient(@LoadBalanced RestClient.Builder builder,
            @Value("${integrations.agendamentos.url:http://agendamento}") String baseUrl) {
        this.client = builder.build();
        this.baseUrl = baseUrl.replaceAll("/$", "");
    }

    public AgendamentoResponse registrarCheckin(Long id) {
        var request = client.patch().uri(baseUrl + "/internal/agendamentos/{id}/check-in", id);
        encaminharToken(request);
        return request.retrieve().body(AgendamentoResponse.class);
    }

    public List<AgendamentoResponse> fila(LocalDate dia, Long idColaborador) {
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/internal/agendamentos/fila");
        if (dia != null) uriBuilder.queryParam("dia", dia);
        if (idColaborador != null) uriBuilder.queryParam("idColaborador", idColaborador);
        URI uri = uriBuilder.build().encode().toUri();
        var request = client.get().uri(uri);
        encaminharToken(request);
        List<AgendamentoResponse> result = request.retrieve()
                .body(new ParameterizedTypeReference<List<AgendamentoResponse>>() {});
        return result == null ? List.of() : result;
    }

    private void encaminharToken(RestClient.RequestHeadersSpec<?> request) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            request.header("Authorization", "Bearer " + jwt.getTokenValue());
        }
    }
}
