package com.dev.hobby.outbound.token.mogo;

import com.dev.hobby.outbound.token.document.RefreshTokenDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RefreshTokenMongoRepository extends MongoRepository<RefreshTokenDocument, String> {

}
