package br.com.graocafe.cardapio.infrastructure.persistence;

import com.mongodb.WriteConcern;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
class MongoConfig {

  // Atlas fora do ar vira erro rápido (503) em vez de prender a requisição; escrita só é confirmada pela maioria do replica set.
  // @Lazy: só é criado junto com o MongoClient, então testes sem Mongo não exigem MONGODB_URI.
  @Bean
  @Lazy
  MongoClientSettingsBuilderCustomizer mongoResiliente(@Value("${MONGODB_URI:}") String mongodbUri) {
    if (mongodbUri.isBlank()) {
      throw new IllegalStateException("MONGODB_URI não definida: configure a string de conexão do MongoDB Atlas (veja .env.example).");
    }
    return settings -> settings
        .writeConcern(WriteConcern.MAJORITY)
        .applyToClusterSettings(c -> c.serverSelectionTimeout(5, TimeUnit.SECONDS))
        .applyToSocketSettings(s -> s.connectTimeout(5, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS));
  }
}
