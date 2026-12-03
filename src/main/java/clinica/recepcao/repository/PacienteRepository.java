package clinica.recepcao.repository;

import clinica.recepcao.domain.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PacienteRepository extends JpaRepository<Paciente, Long>, JpaSpecificationExecutor<Paciente> {
    boolean existsByCpfPaciente(String cpfPaciente);
    boolean existsByCpfPacienteAndIdPacienteNot(String cpfPaciente, Long idPaciente);
}
