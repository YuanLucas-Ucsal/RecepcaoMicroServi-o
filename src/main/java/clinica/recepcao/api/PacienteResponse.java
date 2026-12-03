package clinica.recepcao.api;

import java.time.LocalDate;
import clinica.recepcao.domain.Paciente;

public record PacienteResponse(Long idPaciente, String nomePaciente, String cpfPaciente,
        LocalDate dataNascimentoPaciente, String telefonePaciente, String emailPaciente,
        LocalDate dataCadastroPaciente, Boolean statusPaciente) {

    public static PacienteResponse from(Paciente paciente) {
        return new PacienteResponse(paciente.getIdPaciente(), paciente.getNomePaciente(),
                paciente.getCpfPaciente(), paciente.getDataNascimentoPaciente(), paciente.getTelefonePaciente(),
                paciente.getEmailPaciente(), paciente.getDataCadastroPaciente(), paciente.getStatusPaciente());
    }
}
