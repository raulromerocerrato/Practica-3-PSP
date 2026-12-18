package netmonitor.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class TcpServer {

    private static final int PORT_TCP = 5000;

    private final ClientRegistry registry = new ClientRegistry();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Set<Socket> socketsActius = ConcurrentHashMap.newKeySet();
    private final ServerSocket serverSocket;
    private final UdpBroadcaster broadcaster;
    private volatile boolean aturant = false;

    public TcpServer() throws IOException {
        ServerSocket ss;
        try {
            ss = new ServerSocket(PORT_TCP);
        } catch (IOException e) {
            throw new IOException("No es pot obrir el port TCP " + PORT_TCP + ": " + e.getMessage(), e);
        }
        UdpBroadcaster ub;
        try {
            ub = new UdpBroadcaster(registry);
        } catch (IOException e) {
            ss.close();
            throw new IOException("No es pot obrir el port UDP 6000: " + e.getMessage(), e);
        }
        this.serverSocket = ss;
        this.broadcaster = ub;
    }

    public static void main(String[] args) {
        try {
            new TcpServer().iniciar();
        } catch (IOException e) {
            System.err.println("Error del servidor: " + e.getMessage());
        }
    }

    public void iniciar() {
        System.out.println("NetMonitor escoltant al port TCP " + PORT_TCP);
        try {
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                if (aturant) {
                    socket.close();
                    break;
                }
                socketsActius.add(socket);
                pool.execute(new ClientHandler(socket, registry, broadcaster, this));
            }
        } catch (IOException e) {
            if (!aturant) {
                System.err.println("Error acceptant connexions: " + e.getMessage());
            }
        } finally {
            tancarTot();
        }
    }

    public void aturar() {
        aturant = true;
        try {
            serverSocket.close();
        } catch (IOException e) {
            System.err.println("Error tancant el ServerSocket: " + e.getMessage());
        }
        for (Socket s : socketsActius) {
            try {
                s.close();
            } catch (IOException e) {
                // ja estava tancat
            }
        }
    }

    public boolean isAturant() {
        return aturant;
    }

    public void alliberarSocket(Socket socket) {
        socketsActius.remove(socket);
    }

    private void tancarTot() {
        aturar();
        pool.shutdown();
        try {
            if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        broadcaster.tancar();
        System.out.println("Servidor aturat.");
    }
}