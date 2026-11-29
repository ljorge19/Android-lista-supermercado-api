package android.api.persistence;

import org.springframework.data.mongodb.repository.MongoRepository;

import android.api.model.Lista;
import java.util.List;
import java.util.Optional;

public interface ListaRepository extends MongoRepository<Lista, String> {
	List<Lista> findAllByOwnerId(String ownerId);
	Optional<Lista> findByIdAndOwnerId(String id, String ownerId);
	long deleteByIdAndOwnerId(String id, String ownerId);
}
