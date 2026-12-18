package netmonitor.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ClientRegistry registry;
    private final UdpBroadcaster broadcaster;
    private final TcpServer servidor;

    public ClientHandler(Socket socket, ClientRegistry registry, UdpBroadcaster broadcaster, TcpServer servidor) {
        this.socket = socket;
        this.registry = registry;
        this.broadcaster = broadcaster;
        this.servidor = servidor;
    }

    @Override
    public void run() {
        ClientInfo info = null;
        String ip = socket.getInetAddress().getHostAddress();

        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            info = handshake(in, out);
            if (info == null) {
                return;
            }

            registry.registrarClient(info);
            broadcaster.enviarATots("NEW_CLIENT|" + ip + " s'ha connectat");
            broadcaster.enviarATots("TOTAL|Actualment hi ha " + registry.getTotalClients()
                    + " clients connectats");

            bucleComandes(in, out, ip);

        } catch (IOException e) {
            if (!servidor.isAturant()) {
                System.out.println("Connexió perduda amb " + ip + ": " + e.getMessage());
            }
        } finally {
            tancarSocket();
            if (info != null) {
                netejarClient(info, ip);
            }
        }
    }

    private ClientInfo handshake(BufferedReader in, PrintWriter out) throws IOException {
        String linia = in.readLine();
        if (linia == null) {
            return null;
        }

        String[] parts = linia.trim().split("\\s+");
        if (parts.length != 2 || !parts[0].equals("UDPPORT")) {
            out.println("ERROR|Handshake invàlid: s'esperava UDPPORT <port>");
            return null;
        }

        try {
            int portUdp = Integer.parseInt(parts[1]);
            if (portUdp < 1 || portUdp > 65535) {
                throw new NumberFormatException();
            }
            return new ClientInfo(socket.getInetAddress(), portUdp);
        } catch (NumberFormatException e) {
            out.println("ERROR|Port UDP invàlid");
            return null;
        }
    }

    private void bucleComandes(BufferedReader in, PrintWriter out, String ip) throws IOException {
        String linia;
        while ((linia = in.readLine()) != null) {
            String[] parts = linia.trim().split("\\s+", 2);
            String ordre = parts[0].toUpperCase();

            switch (ordre) {
                case "TIME":
                    out.println(LocalTime.now().truncatedTo(ChronoUnit.SECONDS));
                    break;

                case "ECHO":
                    if (parts.length < 2 || parts[1].isBlank()) {
                        out.println("ERROR|Falta el text: ECHO <text>");
                    } else {
                        out.println("OK");
                        broadcaster.enviarATots("MSG|" + ip + ": " + parts[1]);
                    }
                    break;

                case "COUNT":
                    out.println("CLIENTS|" + registry.getTotalClients());
                    break;

                case "BYE":
                    out.println("BYE");
                    return;

                case "SHUTDOWN":
                    if (socket.getInetAddress().isLoopbackAddress()) {
                        broadcaster.enviarATots("SERVER_DOWN|El servidor s'apaga");
                        servidor.aturar();
                        return;
                    }
                    out.println("ERROR|Permís denegat");
                    break;

                default:
                    out.println("ERROR|Comanda desconeguda");
            }
        }
    }

    private void netejarClient(ClientInfo info, String ip) {
        registry.eliminarClient(info);
        if (servidor.isAturant()) {
            return;
        }
        broadcaster.enviarATots("CLIENT_LEFT|" + ip + " s'ha desconnectat");
        broadcaster.enviarATots("TOTAL|Actualment hi ha " + registry.getTotalClients()
                + " clients connectats");
    }

    private void tancarSocket() {
        servidor.alliberarSocket(socket);
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("Error tancant el socket: " + e.getMessage());
        }
    }
}