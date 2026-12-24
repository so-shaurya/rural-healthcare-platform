package org.sih.healthcare.ml;
import java.util.Map;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.sih.healthcare.exception.MlServiceUnavailableException;
@Component @ConditionalOnProperty(name="sih.ml.triage-service-url") public class HttpTriageAdapter implements TriageAdapter {
 private final RestClient client; private final ObjectMapper objectMapper = new ObjectMapper(); public HttpTriageAdapter(org.sih.healthcare.config.MlProperties p) { SimpleClientHttpRequestFactory f=new SimpleClientHttpRequestFactory(); f.setConnectTimeout(p.connectTimeoutMs()); f.setReadTimeout(p.readTimeoutMs()); client=RestClient.builder().baseUrl(p.triageServiceUrl()).requestFactory(f).build(); }
 public TriagePrediction predict(Map<String,Object> payload) { try { Map<String,Object> r=client.post().uri("/api/triage").contentType(MediaType.APPLICATION_JSON).body(objectMapper.writeValueAsBytes(payload)).retrieve().body(new ParameterizedTypeReference<>(){}); if(r==null||!(r.get("final_class") instanceof String c)) throw new MlServiceUnavailableException("Triage service returned an unusable response"); return new TriagePrediction(c,r); } catch(MlServiceUnavailableException ex){throw ex;} catch(JsonProcessingException ex){throw new IllegalArgumentException("Triage payload cannot be serialized",ex);} catch(RestClientException ex){throw new MlServiceUnavailableException("Triage service is unavailable",ex);} }
}
