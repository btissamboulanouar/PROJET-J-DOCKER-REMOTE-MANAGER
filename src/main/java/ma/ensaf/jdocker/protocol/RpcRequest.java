package ma.ensaf.jdocker.protocol;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RpcRequest {
    public String id;       // identifiant unique (UUID côté client)
    public String type;     // ex: IMAGE_LIST, IMAGE_PULL, CONTAINER_RUN...
    public Object payload;  // données associées (Map / POJO)

    public RpcRequest() {}

    public RpcRequest(String id, String type, Object payload) {
        this.id = id;
        this.type = type;
        this.payload = payload;
    }
}