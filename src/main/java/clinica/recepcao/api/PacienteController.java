package clinica.recepcao.api;

import java.net.URI;
import java.util.List;

import clinica.recepcao.service.PacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pacientes")
@RequiredArgsConstructor
public class PacienteController {

    private final PacienteService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public ResponseEntity<PacienteResponse> criar(@RequestBody @Valid PacienteRequest request) {
        PacienteResponse paciente = service.criar(request);
        return ResponseEntity.created(URI.create("/api/pacientes/" + paciente.idPaciente())).body(paciente);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE','COLABORADOR','MEDICO')")
    public List<PacienteResponse> listar(@RequestParam(required = false) Boolean ativo,
                                        @RequestParam(required = false) String busca) {
        return service.listar(ativo, busca);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE','COLABORADOR','MEDICO')")
    public PacienteResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    // Endpoint usado pelo microsserviço de Agendamento para validar o paciente e copiar o nome.
    @GetMapping("/{id}/referencia-agendamento")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public PacienteReferenciaResponse buscarParaAgendamento(@PathVariable Long id) {
        return service.buscarParaAgendamento(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public PacienteResponse atualizar(@PathVariable Long id, @RequestBody @Valid PacienteRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public PacienteResponse inativar(@PathVariable Long id) {
        return service.alterarStatus(id, false);
    }

    @PatchMapping("/{id}/reativar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','ATENDENTE')")
    public PacienteResponse reativar(@PathVariable Long id) {
        return service.alterarStatus(id, true);
    }
}
