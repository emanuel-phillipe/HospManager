package com.praticamodular.HospManager.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import com.praticamodular.HospManager.model.Consulta;

public interface ConsultaRepository extends MongoRepository<Consulta, String> {
    @Query("{ 'medicoId': ?0 }")
    List<Consulta> findByMedicoId(String medicoId);

    List<Consulta> findByPacienteIdOrderByDataDescHorarioDesc(String pacienteId);
}
