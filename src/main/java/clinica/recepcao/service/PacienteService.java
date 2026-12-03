package clinica.recepcao.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import clinica.recepcao.api.PacienteRequest;
import clinica.recepcao.api.PacienteResponse;
import clinica.recepcao.api.PacienteReferenciaResponse;
import clinica.recepcao.domain.Paciente;
import clinica.recepcao.integration.AuditoriaClient;
import clinica.recepcao.repository.PacienteRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PacienteService {

    private final PacienteRepository repository;
    private final AuditoriaClient auditoria;

    @Transactional
    public PacienteResponse criar(PacienteRequest request) {
        if (repository.existsByCpfPaciente(request.cpfPaciente())) {
            throw new IllegalArgumentException("CPF já cadastrado.");
        }
        Paciente paciente = new Paciente();
        preencher(paciente, request);
        paciente.setDataCadastroPaciente(LocalDate.now());
        paciente.setStatusPaciente(true);
        paciente = salvar(paciente);
        auditoria.registrar("CRIACAO", paciente.getIdPaciente(), "Paciente criado: " + paciente.getNomePaciente());
        return PacienteResponse.from(paciente);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar(Boolean ativo, String busca) {
        return repository.findAll((root, query, criteriaBuilder) -> {
            List<Predicate> filtros = new ArrayList<>();
            if (ativo != null) {
                filtros.add(criteriaBuilder.equal(root.get("statusPaciente"), ativo));
            }
            if (busca != null && !busca.isBlank()) {
                String termo = busca.trim().toLowerCase(Locale.ROOT);
                String nome = "%" + termo.replace("\\", "\\\\")
                        .replace("%", "\\%").replace("_", "\\_") + "%";
                Predicate porNome = criteriaBuilder.like(criteriaBuilder.lower(root.get("nomePaciente")), nome, '\\');
                String digitos = termo.replaceAll("\\D", "");
                filtros.add(digitos.isEmpty() ? porNome
                        : criteriaBuilder.or(porNome,
                                criteriaBuilder.like(root.get("cpfPaciente"), "%" + digitos + "%")));
            }
            return criteriaBuilder.and(filtros.toArray(Predicate[]::new));
        }, Sort.by("nomePaciente").and(Sort.by("idPaciente")))
                .stream().map(PacienteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscar(Long id) {
        return PacienteResponse.from(obter(id));
    }

    @Transactional(readOnly = true)
    public PacienteReferenciaResponse buscarParaAgendamento(Long id) {
        Paciente paciente = obter(id);
        return new PacienteReferenciaResponse(paciente.getIdPaciente(), paciente.getNomePaciente(),
                paciente.getStatusPaciente());
    }

    @Transactional
    public PacienteResponse atualizar(Long id, PacienteRequest request) {
        Paciente paciente = obter(id);
        if (repository.existsByCpfPacienteAndIdPacienteNot(request.cpfPaciente(), id)) {
            throw new IllegalArgumentException("CPF já cadastrado.");
        }
        preencher(paciente, request);
        paciente = salvar(paciente);
        auditoria.registrar("ATUALIZACAO", paciente.getIdPaciente(), "Paciente atualizado: " + paciente.getNomePaciente());
        return PacienteResponse.from(paciente);
    }

    @Transactional
    public PacienteResponse alterarStatus(Long id, boolean ativo) {
        Paciente paciente = obter(id);
        if (Objects.equals(paciente.getStatusPaciente(), ativo)) {
            throw new IllegalArgumentException(ativo ? "Paciente já está ativo." : "Paciente já está inativo.");
        }
        paciente.setStatusPaciente(ativo);
        paciente = repository.saveAndFlush(paciente);
        auditoria.registrar(ativo ? "REATIVACAO" : "INATIVACAO", paciente.getIdPaciente(),
                (ativo ? "Paciente reativado: " : "Paciente inativado: ") + paciente.getNomePaciente());
        return PacienteResponse.from(paciente);
    }

    private void preencher(Paciente paciente, PacienteRequest request) {
        paciente.setNomePaciente(request.nomePaciente());
        paciente.setCpfPaciente(request.cpfPaciente());
        paciente.setDataNascimentoPaciente(request.dataNascimentoPaciente());
        paciente.setTelefonePaciente(request.telefonePaciente());
        paciente.setEmailPaciente(request.emailPaciente());
    }

    private Paciente salvar(Paciente paciente) {
        try {
            return repository.saveAndFlush(paciente);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("Não foi possível salvar: CPF já cadastrado.", exception);
        }
    }

    private Paciente obter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado."));
    }
}
