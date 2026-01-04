package ma.ensaf.jdocker.handlers;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.Frame;
import ma.ensaf.jdocker.docker.DockerClientFactory;
import ma.ensaf.jdocker.protocol.RpcRequest;
import ma.ensaf.jdocker.protocol.RpcResponse;
import ma.ensaf.jdocker.server.ClientHandler;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class ContainerHandler {

    private final DockerClient docker = DockerClientFactory.create();

    public RpcResponse listContainers(String reqId) {
        List<Container> containers = docker.listContainersCmd().withShowAll(true).exec();

        List<Map<String, Object>> data = containers.stream()
                .map(c -> Map.of(
                        "id", c.getId(),
                        "names", c.getNames() == null ? List.of() : Arrays.asList(c.getNames()),
                        "image", c.getImage(),
                        "state", c.getState(),
                        "status", c.getStatus()
                ))
                .collect(Collectors.toList());

        return RpcResponse.ok(reqId, "CONTAINER_LIST_RESULT", Map.of("containers", data));
    }

    public RpcResponse runContainer(RpcRequest req) {
        Map payload = (Map) req.payload;
        String image = (String) payload.get("image");
        String name = (String) payload.get("name");

        var created = docker.createContainerCmd(image).withName(name).exec();
        docker.startContainerCmd(created.getId()).exec();

        return RpcResponse.ok(req.id, "CONTAINER_RUN_RESULT",
                Map.of("id", created.getId(), "name", name));
    }

    public RpcResponse stopContainer(RpcRequest req) {
        Map payload = (Map) req.payload;
        String id = (String) payload.get("id");

        docker.stopContainerCmd(id).exec();
        return RpcResponse.ok(req.id, "CONTAINER_STOP_RESULT", Map.of("id", id));
    }

    public RpcResponse removeContainer(RpcRequest req) {
        Map payload = (Map) req.payload;
        String id = (String) payload.get("id");

        docker.removeContainerCmd(id).withForce(true).exec();
        return RpcResponse.ok(req.id, "CONTAINER_REMOVE_RESULT", Map.of("id", id));
    }

    public void streamLogs(RpcRequest req, BufferedWriter out, ClientHandler.Sender sender) throws Exception {
        Map payload = (Map) req.payload;
        String id = (String) payload.get("id");

        docker.logContainerCmd(id)
                .withStdOut(true)
                .withStdErr(true)
                .withFollowStream(true)
                .exec(new ResultCallback.Adapter<Frame>() {
                    @Override
                    public void onNext(Frame frame) {
                        try {
                            sender.send(out, RpcResponse.stream(req.id, "CONTAINER_LOG",
                                    Map.of("line", new String(frame.getPayload()))));
                        } catch (IOException ignored) {}
                    }

                    @Override
                    public void onComplete() {
                        try {
                            sender.send(out, RpcResponse.done(req.id, "CONTAINER_LOG_END", Map.of()));
                        } catch (IOException ignored) {}
                    }
                });
    }
}
