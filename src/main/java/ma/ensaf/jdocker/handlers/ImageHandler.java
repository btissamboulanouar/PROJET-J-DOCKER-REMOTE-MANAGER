package ma.ensaf.jdocker.handlers;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.Image;
import com.github.dockerjava.api.model.PullResponseItem;
import ma.ensaf.jdocker.docker.DockerClientFactory;
import ma.ensaf.jdocker.protocol.RpcRequest;
import ma.ensaf.jdocker.protocol.RpcResponse;
import ma.ensaf.jdocker.server.ClientHandler;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class ImageHandler {

    private final DockerClient docker = DockerClientFactory.create();

    public RpcResponse listImages(String reqId) {
        List<Image> images = docker.listImagesCmd().exec();

        List<Map<String, Object>> data = images.stream()
                .map(img -> Map.of(
                        "id", img.getId(),
                        "tags", img.getRepoTags() == null ? List.of() : Arrays.asList(img.getRepoTags()),
                        "size", img.getSize()
                ))
                .collect(Collectors.toList());

        return RpcResponse.ok(reqId, "IMAGE_LIST_RESULT", Map.of("images", data));
    }

    public void pullImage(RpcRequest req, BufferedWriter out, ClientHandler.Sender sender) throws Exception {
        Map payload = (Map) req.payload;
        String repo = (String) payload.get("repo");
        String tag = (String) payload.getOrDefault("tag", "latest");

        docker.pullImageCmd(repo).withTag(tag).exec(new PullImageResultCallback() {
            @Override
            public void onNext(PullResponseItem item) {
                try {
                    sender.send(out, RpcResponse.stream(req.id, "IMAGE_PULL_PROGRESS",
                            Map.of("status", item.getStatus(),
                                    "progress", item.getProgress(),
                                    "id", item.getId())));
                } catch (IOException ignored) {}
                super.onNext(item);
            }

            @Override
            public void onComplete() {
                try {
                    sender.send(out, RpcResponse.done(req.id, "IMAGE_PULL_DONE",
                            Map.of("repo", repo, "tag", tag)));
                } catch (IOException ignored) {}
                super.onComplete();
            }
        }).awaitCompletion();
    }
}
