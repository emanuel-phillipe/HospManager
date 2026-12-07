package com.praticamodular.HospManager.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.praticamodular.HospManager.model.AtendimentoEmergencia;
public interface EmergenciaRepository extends MongoRepository<AtendimentoEmergencia, String> {
    List<AtendimentoEmergencia> findByMedicoId(String id);
    List<AtendimentoEmergencia> findByPacienteId(String id);
}
