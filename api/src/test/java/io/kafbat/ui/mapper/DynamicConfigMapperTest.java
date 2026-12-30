package io.kafbat.ui.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.kafbat.ui.config.auth.OAuthProperties;
import io.kafbat.ui.util.DynamicConfigOperations.PropertiesStructure;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerProperties;
import org.springframework.core.io.FileSystemResource;

class DynamicConfigMapperTest {

  @Test
  void resourceServerSurvivesRoundTrip() throws Exception {
    var resourceServer = new OAuth2ResourceServerProperties();
    resourceServer.getJwt().setIssuerUri("https://issuer.example.com");
    resourceServer.getJwt().setJwkSetUri("https://issuer.example.com/jwks");
    resourceServer.getJwt().setAudiences(List.of("kafka-ui"));
    var publicKeyLocation = new FileSystemResource("public.pem");
    resourceServer.getJwt().setPublicKeyLocation(publicKeyLocation);
    resourceServer.getOpaquetoken().setIntrospectionUri("https://issuer.example.com/introspect");

    var mapper = new DynamicConfigMapperImpl();
    var dto = mapper.toDto(properties(resourceServer));
    assertThat(dto.getAuth().getOauth2().getResourceServer().getJwt().getPublicKeyLocation())
        .isEqualTo(publicKeyLocation.getURI().toString());

    var restored = mapper.fromDto(dto).getAuth().getOauth2().getResourceServer();
    assertThat(restored.getJwt().getPublicKeyLocation().getURI())
        .isEqualTo(publicKeyLocation.getURI());
    assertThat(restored)
        .usingRecursiveComparison()
        .ignoringFields("jwt.publicKeyLocation")
        .isEqualTo(resourceServer);
  }

  @Test
  void resourceServerWithoutPublicKeyLocationSurvivesRoundTrip() {
    var resourceServer = new OAuth2ResourceServerProperties();
    resourceServer.getJwt().setIssuerUri("https://issuer.example.com");

    assertThat(roundTrip(resourceServer))
        .usingRecursiveComparison()
        .isEqualTo(resourceServer);
  }

  private static OAuth2ResourceServerProperties roundTrip(OAuth2ResourceServerProperties resourceServer) {
    var mapper = new DynamicConfigMapperImpl();
    return mapper.fromDto(mapper.toDto(properties(resourceServer))).getAuth().getOauth2().getResourceServer();
  }

  private static PropertiesStructure properties(OAuth2ResourceServerProperties resourceServer) {
    var oauth2 = new OAuthProperties();
    oauth2.setResourceServer(resourceServer);
    return PropertiesStructure.builder()
        .auth(PropertiesStructure.Auth.builder().oauth2(oauth2).build())
        .build();
  }
}
