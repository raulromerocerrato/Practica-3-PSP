package netmonitor.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpServer {

    private static final int PORT_TCP = 5000;

    public static void main(String[] args) {
        ClientRegistry registry = new ClientRegistry();
        ExecutorService pool = Executors.newCachedThreadPool();
        UdpBroadcaster broadcaster = null;

        try (ServerSocket serverSocket = new ServerSocket(PORT_TCP)) {
            broadcaster = new UdpBroadcaster(registry);
            System.out.println("NetMonitor escoltant al port TCP " + PORT_TCP);

            while (true) {
                Socket socket = serverSocket.accept();
                pool.execute(new ClientHandler(socket, registry, broadcaster));
            }
        } catch (IOException e) {
            System.err.println("Error del servidor: " + e.getMessage());
        } finally {
            pool.shutdown();
            if (broadcaster != null) {
                broadcaster.tancar();
            }
        }
    }
}