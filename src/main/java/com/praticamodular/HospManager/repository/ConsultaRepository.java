package com.praticamodular.HospManager.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import com.praticamodular.HospManager.model.Consulta;
import com.praticamodular.HospManager.model.enums.StatusConsulta;

public interface ConsultaRepository extends MongoRepository<Consulta, String> {
    List<Consulta> findByStatus(StatusConsulta status);

    @Query("{ 'medicoId': ?0 }")
    List<Consulta> findByMedicoId(String medicoId);

    List<Consulta> findByPacienteIdOrderByDataDescHorarioDesc(String pacienteId);
}
