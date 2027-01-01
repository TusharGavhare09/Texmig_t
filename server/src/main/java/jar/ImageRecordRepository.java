package jar;

import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface ImageRecordRepository extends MongoRepository<ImageRecord, String> {
    List<ImageRecord> findTop12ByUserIdOrderByIdDesc(String userId);
}
