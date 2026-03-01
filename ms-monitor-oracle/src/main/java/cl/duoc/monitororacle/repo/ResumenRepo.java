package cl.duoc.monitororacle.repo;

import cl.duoc.monitororacle.entity.ResumenDia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ResumenRepo extends JpaRepository<ResumenDia, Long> {

  List<ResumenDia> findByFecha(LocalDate fecha);

  List<ResumenDia> findByVehiculoIdAndFecha(String vehiculoId, LocalDate fecha);
}
