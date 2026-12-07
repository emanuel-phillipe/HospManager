package com.praticamodular.HospManager.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.praticamodular.HospManager.model.AtendimentoEmergencia;
import com.praticamodular.HospManager.model.enums.StatusEmergencia;
public interface EmergenciaRepository extends MongoRepository<AtendimentoEmergencia, String> {
    List<AtendimentoEmergencia> findByStatus(StatusEmergencia status);
    List<AtendimentoEmergencia> findByMedicoId(String id);
    List<AtendimentoEmergencia> findByPacienteId(String id);
}
