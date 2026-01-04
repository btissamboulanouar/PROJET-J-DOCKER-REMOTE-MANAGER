package ma.ensaf.jdocker.server;

import ma.ensaf.jdocker.handlers.ContainerHandler;
import ma.ensaf.jdocker.handlers.ImageHandler;
import ma.ensaf.jdocker.protocol.RpcRequest;
import ma.ensaf.jdocker.protocol.RpcResponse;
import ma.ensaf.jdocker.util.JsonUtil;

import java.io.*;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ImageHandler imageHandler;
    private final ContainerHandler containerHandler;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        this.imageHandler = new ImageHandler();
        this.containerHandler = new ContainerHandler();
    }

    @Override
    public void run() {
        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))
        ) {
            String line;
            while ((line = in.readLine()) != null) {
                RpcRequest req = JsonUtil.mapper().readValue(line, RpcRequest.class);
                handle(req, out);
            }
        } catch (Exception e) {
            System.out.println("[SERVER] Client disconnected: " + e.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void send(BufferedWriter out, RpcResponse resp) throws IOException {
        out.write(JsonUtil.mapper().writeValueAsString(resp));
        out.write("\n");
        out.flush();
    }

    private void handle(RpcRequest req, BufferedWriter out) throws IOException {
        try {
            switch (req.type) {

                // IMAGES
                case "IMAGE_LIST" -> send(out, imageHandler.listImages(req.id));
                case "IMAGE_PULL" -> imageHandler.pullImage(req, out, this::send);

                // CONTAINERS
                case "CONTAINER_LIST" -> send(out, containerHandler.listContainers(req.id));
                case "CONTAINER_RUN" -> send(out, containerHandler.runContainer(req));
                case "CONTAINER_STOP" -> send(out, containerHandler.stopContainer(req));
                case "CONTAINER_REMOVE" -> send(out, containerHandler.removeContainer(req));
                case "CONTAINER_LOGS_STREAM" -> containerHandler.streamLogs(req, out, this::send);

                default -> send(out, RpcResponse.error(req.id, "UNKNOWN", "Unknown command: " + req.type));
            }
        } catch (Exception ex) {
            send(out, RpcResponse.error(req.id, req.type + "_ERROR", ex.getMessage()));
        }
    }

    @FunctionalInterface
    public interface Sender {
        void send(BufferedWriter out, RpcResponse resp) throws IOException;
    }
}
