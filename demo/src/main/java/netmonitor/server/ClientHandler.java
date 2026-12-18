package netmonitor.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ClientRegistry registry;
    private final UdpBroadcaster broadcaster;

    public ClientHandler(Socket socket, ClientRegistry registry, UdpBroadcaster broadcaster) {
        this.socket = socket;
        this.registry = registry;
        this.broadcaster = broadcaster;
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

            bucleComandes(in, out);

        } catch (IOException e) {
            System.err.println("Connexió perduda amb " + ip + ": " + e.getMessage());
        } finally {
            tancarSocket();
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

    private void bucleComandes(BufferedReader in, PrintWriter out) throws IOException {
        String linia;
        while ((linia = in.readLine()) != null) {
            String comanda = linia.trim();

            if (comanda.equals("BYE")) {
                out.println("BYE");
                break;
            }
            out.println("ERROR|Comanda desconeguda");
        }
    }

    private void tancarSocket() {
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("Error tancant el socket: " + e.getMessage());
        }
    }
}