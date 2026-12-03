package clinica.recepcao.api;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AgendamentoResponse(Long idAgendamento, LocalDate diaAgendamento, LocalTime horarioAgendamento,
        String status, Long idPaciente, String nomePaciente, Long idColaborador, String nomeColaborador,
        LocalDate dataCadastroAgendamento, String motivoCancelamento, LocalDateTime chegada) {
}
