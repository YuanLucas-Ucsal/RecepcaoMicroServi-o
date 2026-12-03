package clinica.recepcao.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import clinica.recepcao.integration.AgendamentoClient;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recepcao")
@RequiredArgsConstructor
public class RecepcaoController {

    private final AgendamentoClient agendamentos;

    @PatchMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public AgendamentoResponse checkin(@PathVariable Long id) {
        // A recepção registra a chegada; o status do agendamento permanece AGENDADO.
        return agendamentos.registrarCheckin(id);
    }

    @GetMapping("/fila")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE','COLABORADOR')")
    public List<AgendamentoResponse> fila(@RequestParam(required = false) LocalDate dia,
            @RequestParam(required = false) Long idColaborador, Authentication authentication) {
        if (isProfessional(authentication)) {
            Long ownId = collaboratorId(authentication);
            if (idColaborador != null && !Objects.equals(idColaborador, ownId)) {
                throw new AccessDeniedException("O profissional só pode consultar a própria fila.");
            }
            idColaborador = ownId;
        }
        return agendamentos.fila(dia, idColaborador);
    }

    private boolean isProfessional(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_COLABORADOR"));
    }

    private Long collaboratorId(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Token sem identificação do profissional.");
        }
        Object id = jwt.getClaim("idUsuario");
        if (id == null) id = jwt.getClaim("idColaborador"); // compatibilidade com tokens antigos
        if (id == null) throw new AccessDeniedException("O JWT do colaborador precisa conter a claim idUsuario.");
        try {
            Long valor = Long.valueOf(id.toString());
            if (valor <= 0) throw new NumberFormatException();
            return valor;
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("A claim idUsuario do colaborador é inválida.");
        }
    }
}
