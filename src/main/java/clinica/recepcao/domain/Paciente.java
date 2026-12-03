package clinica.recepcao.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pacientes", schema = "recepcao",
       uniqueConstraints = @UniqueConstraint(name = "uk_paciente_cpf", columnNames = "cpf_paciente"))
@Getter
@Setter
@NoArgsConstructor
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPaciente;

    @Column(nullable = false, length = 150)
    private String nomePaciente;

    @Column(name = "cpf_paciente", nullable = false, length = 11)
    private String cpfPaciente;

    private LocalDate dataNascimentoPaciente;
    private String telefonePaciente;
    private String emailPaciente;

    @Column(nullable = false)
    private LocalDate dataCadastroPaciente;

    @Column(nullable = false)
    private Boolean statusPaciente = true;

    @Version
    private Long versao;
}
