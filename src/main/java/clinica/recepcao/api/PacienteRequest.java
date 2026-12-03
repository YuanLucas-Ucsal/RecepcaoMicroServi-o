package clinica.recepcao.api;

import java.time.LocalDate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PacienteRequest(
        @NotBlank(message = "Nome do paciente é obrigatório")
        @Size(max = 150) String nomePaciente,
        @NotBlank(message = "CPF do paciente é obrigatório")
        @Pattern(regexp = "\\d{11}", message = "CPF deve ter 11 dígitos") String cpfPaciente,
        @PastOrPresent(message = "Data de nascimento não pode ser futura") LocalDate dataNascimentoPaciente,
        @Pattern(regexp = "\\d{10,11}", message = "Telefone deve ter 10 ou 11 dígitos") String telefonePaciente,
        @Email(message = "E-mail inválido") @Size(max = 150) String emailPaciente) {

    public PacienteRequest {
        nomePaciente = nomePaciente == null ? null : nomePaciente.trim();
        cpfPaciente = cpfPaciente == null ? null : cpfPaciente.replaceAll("[.\\-\\s]", "");
        telefonePaciente = telefonePaciente == null || telefonePaciente.isBlank()
                ? null : telefonePaciente.replaceAll("[()\\-\\s]", "");
        emailPaciente = emailPaciente == null || emailPaciente.isBlank() ? null : emailPaciente.trim();
    }
}
