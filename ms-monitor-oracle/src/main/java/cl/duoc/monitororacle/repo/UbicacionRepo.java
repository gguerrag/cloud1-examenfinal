package cl.duoc.monitororacle.repo;

import cl.duoc.monitororacle.entity.UbicacionEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface UbicacionRepo extends JpaRepository<UbicacionEvento, Long> {

  List<UbicacionEvento> findByVehiculoIdAndTsEventoBetween(
      String vehiculoId, Instant start, Instant end);

  List<UbicacionEvento> findByVehiculoId(String vehiculoId);

  @Query("SELECT DISTINCT u.vehiculoId FROM UbicacionEvento u")
  List<String> findDistinctVehiculoIds();
}
