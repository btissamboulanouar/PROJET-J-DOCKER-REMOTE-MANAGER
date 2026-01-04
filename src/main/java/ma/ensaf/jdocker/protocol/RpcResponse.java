package ma.ensaf.jdocker.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class RpcResponse {
    public String id;       // même id que la requête
    public String status;   // OK | ERROR | STREAM | DONE
    public String type;     // ex: IMAGE_LIST_RESULT, IMAGE_PULL_PROGRESS...
    public Object payload;  // réponse (Map / POJO)

    public RpcResponse() {}

    public RpcResponse(String id, String status, String type, Object payload) {
        this.id = id;
        this.status = status;
        this.type = type;
        this.payload = payload;
    }

    public static RpcResponse ok(String id, String type, Object payload) {
        return new RpcResponse(id, "OK", type, payload);
    }

    public static RpcResponse stream(String id, String type, Object payload) {
        return new RpcResponse(id, "STREAM", type, payload);
    }

    public static RpcResponse done(String id, String type, Object payload) {
        return new RpcResponse(id, "DONE", type, payload);
    }

    public static RpcResponse error(String id, String type, String message) {
        return new RpcResponse(id, "ERROR", type, Map.of("message", message));
    }
}
