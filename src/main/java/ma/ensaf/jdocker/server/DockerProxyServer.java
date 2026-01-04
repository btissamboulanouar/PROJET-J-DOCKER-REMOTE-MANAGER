package ma.ensaf.jdocker.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DockerProxyServer {

    private final int port;
    private final ExecutorService pool;

    public DockerProxyServer(int port) {
        this.port = port;
        this.pool = Executors.newCachedThreadPool();
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[SERVER] Listening on port " + port);

            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("[SERVER] Client connected: " + client.getRemoteSocketAddress());
                pool.submit(new ClientHandler(client));
            }
        }
    }

    public static void main(String[] args) throws Exception {
        int port = 9090;
        new DockerProxyServer(port).start();
    }
}
