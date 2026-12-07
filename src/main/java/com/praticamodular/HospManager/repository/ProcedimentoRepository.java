package com.praticamodular.HospManager.repository;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.praticamodular.HospManager.model.ProcedimentoCirurgico;
import com.praticamodular.HospManager.model.enums.StatusProcedimento;
public interface ProcedimentoRepository extends MongoRepository<ProcedimentoCirurgico, String> {
    List<ProcedimentoCirurgico> findByStatus(StatusProcedimento status);
    List<ProcedimentoCirurgico> findByCirurgiaoId(String id);
    List<ProcedimentoCirurgico> findByPacienteId(String id);
    List<ProcedimentoCirurgico> findBySala(String sala);
}
